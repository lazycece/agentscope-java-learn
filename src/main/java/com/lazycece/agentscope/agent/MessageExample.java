package com.lazycece.agentscope.agent;

import com.lazycece.rapidf.utils.json.JsonUtils;
import io.agentscope.core.ReActAgent;
import io.agentscope.core.agent.RuntimeContext;
import io.agentscope.core.message.AssistantMessage;
import io.agentscope.core.message.Base64Source;
import io.agentscope.core.message.DataBlock;
import io.agentscope.core.message.Msg;
import io.agentscope.core.message.SystemMessage;
import io.agentscope.core.message.TextBlock;
import io.agentscope.core.message.UserMessage;
import io.agentscope.core.tool.Toolkit;
import java.util.List;

/**
 * @author lazycece
 * @date 2026/12/13
 */
public class MessageExample {

    public static void main(String[] args) {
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
        Msg msg = agent.call(List.of(message()), ctx)
                .block();
        System.out.println(msg.getTextContent());
        System.out.println(JsonUtils.toJSONString(msg));

    }

    private static Msg  message(){
        // 用户消息 —— 文本
        UserMessage userText = new UserMessage("user", "这张图片里有什么？");

    // 多模态用户消息
        UserMessage userMulti =
                new UserMessage(
                        "user",
                        TextBlock.builder().text("描述这张图片：").build(),
                        DataBlock.builder()
                                .source(Base64Source.builder()
                                        .data("...")
                                        .mediaType("image/png")
                                        .build())
                                .build());

// 系统消息 —— 仅文本
        SystemMessage systemMsg = new SystemMessage("system", "你是一个有用的助手。");

// 助手消息 —— 允许所有块类型
        AssistantMessage assistantMsg = new AssistantMessage("agent", "结果如下...");
        return userText;
    }
}
