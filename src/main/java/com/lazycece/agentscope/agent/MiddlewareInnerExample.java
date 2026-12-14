package com.lazycece.agentscope.agent;

import io.agentscope.core.ReActAgent;
import io.agentscope.core.agent.RuntimeContext;
import io.agentscope.core.message.Msg;
import io.agentscope.core.middleware.FinalAnswerFilterMiddleware;
import io.agentscope.core.tool.Toolkit;
import io.agentscope.core.tool.builtin.TodoTools;
import io.agentscope.core.tracing.OtelTracingMiddleware;
import io.opentelemetry.exporter.otlp.http.trace.OtlpHttpSpanExporter;
import io.opentelemetry.sdk.OpenTelemetrySdk;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.export.BatchSpanProcessor;
import java.util.List;

/**
 * @author lazycece
 * @date 2026/12/13
 */
public class MiddlewareInnerExample {

    public static void main(String[] args) {
//        otelTracingMiddleware();
//        taskReminderMiddleware();
        finalAnswerFilterMiddleware();
    }

    public static void finalAnswerFilterMiddleware (){
        Toolkit toolkit = new Toolkit();
        toolkit.registerTool(new TodoTools());

        ReActAgent agent =
                ReActAgent.builder()
                        .name("my_agent")
                        .sysPrompt("你是一个有帮助的助手。")
                        // 由 ModelRegistry 解析；自动读取 DASHSCOPE_API_KEY
                        // 切换其他厂商时改成 "openai:gpt-5.5" / "anthropic:claude-sonnet-4-5"
                        // / "deepseek:deepseek-v4-flash" / "gemini:gemini-2.0-flash" / "ollama:llama3" 即可。
                        .model("deepseek:deepseek-v4-flash")
                        .middleware(new FinalAnswerFilterMiddleware())
                        .toolkit(toolkit)
                        .build();
        RuntimeContext ctx = RuntimeContext.builder()
                .sessionId("123").userId("demo").build();
        Msg msg = agent.call("今天天气怎么样？", ctx)
                .block();
        System.out.println(msg.getTextContent());
    }

    public static void taskReminderMiddleware(){
        Toolkit toolkit = new Toolkit();
        toolkit.registerTool(new TodoTools());

        ReActAgent agent =
                ReActAgent.builder()
                        .name("my_agent")
                        .sysPrompt("你是一个有帮助的助手。")
                        // 由 ModelRegistry 解析；自动读取 DASHSCOPE_API_KEY
                        // 切换其他厂商时改成 "openai:gpt-5.5" / "anthropic:claude-sonnet-4-5"
                        // / "deepseek:deepseek-v4-flash" / "gemini:gemini-2.0-flash" / "ollama:llama3" 即可。
                        .model("deepseek:deepseek-v4-flash")
                        .enableTaskList(true)
                        .toolkit(toolkit)
                        .build();
        RuntimeContext ctx = RuntimeContext.builder()
                .sessionId("123").userId("demo").build();
        Msg msg = agent.call("今天天气怎么样？", ctx)
                .block();
        System.out.println(msg.getTextContent());
    }

    public static void otelTracingMiddleware() {

        String endpoint =
                System.getenv().getOrDefault(
                        "OTEL_EXPORTER_OTLP_ENDPOINT", "http://localhost:4318/v1/traces");
        String authorization = System.getenv("OTEL_EXPORTER_OTLP_AUTHORIZATION");

        var exporterBuilder = OtlpHttpSpanExporter.builder().setEndpoint(endpoint);
        if (authorization != null && !authorization.isBlank()) {
            exporterBuilder.addHeader("Authorization", authorization);
        }

        SdkTracerProvider tracerProvider =
                SdkTracerProvider.builder()
                        .addSpanProcessor(
                                BatchSpanProcessor.builder(exporterBuilder.build()).build())
                        .build();

        OpenTelemetrySdk.builder()
                .setTracerProvider(tracerProvider)
                .buildAndRegisterGlobal();
        Runtime.getRuntime().addShutdownHook(new Thread(tracerProvider::close));

        ReActAgent agent =
                ReActAgent.builder()
                        .name("my_agent")
                        .sysPrompt("你是一个有帮助的助手。")
                        // 由 ModelRegistry 解析；自动读取 DASHSCOPE_API_KEY
                        // 切换其他厂商时改成 "openai:gpt-5.5" / "anthropic:claude-sonnet-4-5"
                        // / "deepseek:deepseek-v4-flash" / "gemini:gemini-2.0-flash" / "ollama:llama3" 即可。
                        .model("deepseek:deepseek-v4-flash")
                        .middlewares(List.of(new OtelTracingMiddleware()))
                        .toolkit(new Toolkit())
                        .build();


        RuntimeContext ctx = RuntimeContext.builder()
                .sessionId("123").userId("demo").build();
        Msg msg = agent.call("今天天气怎么样？", ctx)
                .block();
        System.out.println(msg.getTextContent());
    }
}
