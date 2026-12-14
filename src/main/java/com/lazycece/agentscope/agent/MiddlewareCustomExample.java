package com.lazycece.agentscope.agent;

import io.agentscope.core.ReActAgent;
import io.agentscope.core.agent.Agent;
import io.agentscope.core.agent.RuntimeContext;
import io.agentscope.core.event.AgentEvent;
import io.agentscope.core.message.Msg;
import io.agentscope.core.middleware.AgentInput;
import io.agentscope.core.middleware.FinalAnswerFilterMiddleware;
import io.agentscope.core.middleware.MiddlewareBase;
import io.agentscope.core.middleware.ModelCallInput;
import io.agentscope.core.middleware.ReasoningInput;
import io.agentscope.core.model.Model;
import io.agentscope.core.model.ModelRegistry;
import io.agentscope.core.tool.Toolkit;
import io.agentscope.core.tool.builtin.TodoTools;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Function;
import java.util.function.Supplier;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * @author lazycece
 * @date 2026/12/14
 */
public class MiddlewareCustomExample {

    public static void main(String[] args) {
//        Toolkit toolkit = new Toolkit();
//        toolkit.registerTool(new TodoTools());

        ReActAgent agent =
                ReActAgent.builder()
                        .name("my_agent")
                        .sysPrompt("你是一个有帮助的助手。")
                        // 由 ModelRegistry 解析；自动读取 DASHSCOPE_API_KEY
                        // 切换其他厂商时改成 "openai:gpt-5.5" / "anthropic:claude-sonnet-4-5"
                        // / "deepseek:deepseek-v4-flash" / "gemini:gemini-2.0-flash" / "ollama:llama3" 即可。
                        .model("deepseek:deepseek-v4-flash")
                        .middlewares(List.of(/*new FullObservabilityMiddleware()
                                ,*/ new TimingMiddleware()
                                , new RateLimitMiddleware(Duration.ofMillis(1000))
                                , new DynamicContextMiddleware(() -> "Time: " + Instant.now())
                                , new ModelFallbackMiddleware(
                                        ModelRegistry.resolve("deepseek:deepseek-v4-flash"))))
//                        .toolkit(toolkit)
                        .build();
        RuntimeContext ctx = RuntimeContext.builder()
                .sessionId("123").userId("demo").build();
        Msg msg = agent.call("今天天气怎么样？", ctx)
                .block();
        System.out.println(msg.getTextContent());
    }

    public static class TimingMiddleware implements MiddlewareBase {

        @Override
        public int order() {
            // mw1 前 → mw2 前 → 内部逻辑 → mw2 后 → mw1 后
            return 0;
        }

        @Override
        public Flux<AgentEvent> onModelCall(
                Agent agent,RuntimeContext ctx,  ModelCallInput input,
                Function<ModelCallInput, Flux<AgentEvent>> next) {
            long start = System.nanoTime();
            return next.apply(input)
                    .doFinally(sig -> {
                        long ms = (System.nanoTime() - start) / 1_000_000;
                        System.out.println(
                                "[timing] " + agent.getName() + ": " + ms + "ms");
                    });
        }
    }

    public static class RateLimitMiddleware implements MiddlewareBase {

        private final long minIntervalMs;
        private final AtomicLong lastCall = new AtomicLong(0);

        public RateLimitMiddleware(Duration minInterval) {
            this.minIntervalMs = minInterval.toMillis();
        }

        @Override
        public int order() {
            // mw1 前 → mw2 前 → 内部逻辑 → mw2 后 → mw1 后
            return 3;
        }

        @Override
        public Flux<AgentEvent> onModelCall(
                Agent agent,RuntimeContext ctx,  ModelCallInput input,
                Function<ModelCallInput, Flux<AgentEvent>> next) {
            long now = System.currentTimeMillis();
            long wait = minIntervalMs - (now - lastCall.get());
            Mono<Void> delay = wait > 0 ? Mono.delay(Duration.ofMillis(wait)).then() : Mono.empty();
            return delay.thenMany(next.apply(input))
                    .doOnSubscribe(s -> lastCall.set(System.currentTimeMillis()));
        }
    }

    public static class DynamicContextMiddleware implements MiddlewareBase {

        private final Supplier<String> contextFn;

        public DynamicContextMiddleware(Supplier<String> contextFn) {
            this.contextFn = contextFn;
        }

        @Override
        public int order() {
            // mw1 前 → mw2 前 → 内部逻辑 → mw2 后 → mw1 后
            return 2;
        }

        @Override
        public Mono<String> onSystemPrompt(Agent agent, RuntimeContext ctx, String currentPrompt) {
            return Mono.just(currentPrompt + "\n\n## Current Context\n" + contextFn.get());
        }
    }

    public static class ModelFallbackMiddleware implements MiddlewareBase {

        private final Model fallback;

        public ModelFallbackMiddleware(Model fallback) {
            this.fallback = fallback;
        }

        @Override
        public int order() {
            // mw1 前 → mw2 前 → 内部逻辑 → mw2 后 → mw1 后
            return 1;
        }

        @Override
        public Flux<AgentEvent> onModelCall(
                Agent agent,RuntimeContext ctx,  ModelCallInput input,
                Function<ModelCallInput, Flux<AgentEvent>> next) {
            return next.apply(input)
                    .onErrorResume(err -> {
                        System.err.println("Primary model failed: " + err.getMessage()
                                + ", switching to fallback");
                        return next.apply(
                                new ModelCallInput(
                                        input.messages(),
                                        input.tools(),
                                        input.options(),
                                        fallback));
                    });
        }
    }


    /**
     * 同时观察 agent / reasoning / model_call / system_prompt 四个位置。
     */
    public static class FullObservabilityMiddleware implements MiddlewareBase {

        @Override
        public int order() {
            // mw1 前 → mw2 前 → 内部逻辑 → mw2 后 → mw1 后
            return 10;
        }

        @Override
        public Flux<AgentEvent> onAgent(
                Agent agent, RuntimeContext ctx, AgentInput input,
                Function<AgentInput, Flux<AgentEvent>> next) {
            System.out.println("[agent] start for " + agent.getName());
            return next.apply(input)
                    .doOnComplete(() -> System.out.println("[agent] end for " + agent.getName()));
        }

        @Override
        public Flux<AgentEvent> onReasoning(
                Agent agent, RuntimeContext ctx, ReasoningInput input,
                Function<ReasoningInput, Flux<AgentEvent>> next) {
            System.out.println("[reasoning] start");
            return next.apply(input).doOnComplete(() -> System.out.println("[reasoning] end"));
        }

        @Override
        public Flux<AgentEvent> onModelCall(
                Agent agent, RuntimeContext ctx, ModelCallInput input,
                Function<ModelCallInput, Flux<AgentEvent>> next) {
            System.out.println("[model_call] " + input.model().getClass().getSimpleName());
            return next.apply(input).doOnComplete(() -> System.out.println("[model_call] done"));
        }

        @Override
        public Mono<String> onSystemPrompt(Agent agent, RuntimeContext ctx, String currentPrompt) {
            System.out.println("[system_prompt] length=" + currentPrompt.length());
            return Mono.just(currentPrompt);
        }
    }
}
