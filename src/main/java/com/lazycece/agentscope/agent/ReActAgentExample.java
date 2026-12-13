package com.lazycece.agentscope.agent;

import io.agentscope.core.ReActAgent;
import io.agentscope.core.agent.RuntimeContext;
import io.agentscope.core.agent.config.FailoverListener;
import io.agentscope.core.message.Msg;
import io.agentscope.core.message.UserMessage;
import io.agentscope.core.model.Model;
import io.agentscope.core.state.JsonFileAgentStateStore;
import io.agentscope.core.tool.Toolkit;
import java.nio.file.Paths;
import java.util.List;

/**
 * @author lazycece
 * @date 2026/12/9
 */
public class ReActAgentExample {

    public static void main(String[] args) {
//        agent();
        agentSessions();
    }

    private static void agentSessions() {
// 应用启动时创建一个 agent 实例（单例）
        ReActAgent agent = ReActAgent.builder()
                .name("assistant")
                .sysPrompt("你是一个有帮助的助手。")
                .model("deepseek:deepseek-v4-flash")
//                .model("dashscope:qwen-plus")
                .maxRetries(3)
                .fallbackModel("deepseek:deepseek-v4-flash")
                .failoverListener(new FailoverListener() {
                    @Override
                    public void onFailover(Model primary, Throwable error) {
                        System.out.println(primary.getModelName());
                        System.out.println(error);
                    }
                })
                .stateStore(new JsonFileAgentStateStore(
                        Paths.get(System.getProperty("user.home"), ".agentscope/sessions")))
                .build();

// 在 HTTP handler 中——不同请求传入不同 RuntimeContext，各自隔离
        Msg msg = agent.call(List.of(new UserMessage("你好，今天天气怎么样？")),
                RuntimeContext.builder().userId("alice").sessionId("session-1").build()).block();
        System.out.println(msg.getTextContent());

//        msg = agent.call(List.of(new UserMessage("Hi there")),
//                RuntimeContext.builder().userId("bob").sessionId("session-2").build()).block();
        msg = agent.call(List.of(new UserMessage("我刚刚问了你什么问题？")),
                RuntimeContext.builder().userId("alice").sessionId("session-1").build()).block();
        System.out.println(msg.getTextContent());

        msg = agent.call(List.of(new UserMessage("上海今天的天气怎么样？")), WeatherResponse.class,
                RuntimeContext.builder().userId("alice").sessionId("session-1").build()).block();
        System.out.println(msg.getTextContent());
    }

    public record WeatherResponse(String location, String temperature, String condition) {

    }


    private static void agent() {
        ReActAgent agent =
                ReActAgent.builder()
                        .name("my_agent")
                        .sysPrompt("你是一个有帮助的助手。")
                        // 由 ModelRegistry 解析；自动读取 DASHSCOPE_API_KEY
                        // 切换其他厂商时改成 "openai:gpt-5.5" / "anthropic:claude-sonnet-4-5"
                        // / "deepseek:deepseek-v4-flash" / "gemini:gemini-2.0-flash" / "ollama:llama3" 即可。
                        .model("deepseek:deepseek-v4-flash")
                        .toolkit(new Toolkit())
                        .build();

        RuntimeContext ctx = RuntimeContext.builder()
                .sessionId("123").userId("demo").build();
        Msg msg = agent.call("今天天气怎么样？", ctx)
                .block();
        System.out.println(msg.getTextContent());

    }

}
