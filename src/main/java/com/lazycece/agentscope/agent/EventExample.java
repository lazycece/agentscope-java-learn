package com.lazycece.agentscope.agent;

import com.lazycece.rapidf.utils.json.JsonUtils;
import io.agentscope.core.ReActAgent;
import io.agentscope.core.agent.RuntimeContext;
import io.agentscope.core.event.AgentEndEvent;
import io.agentscope.core.event.AgentStartEvent;
import io.agentscope.core.event.TextBlockDeltaEvent;
import io.agentscope.core.event.ToolCallStartEvent;
import io.agentscope.core.event.ToolResultEndEvent;
import io.agentscope.core.message.Msg;
import io.agentscope.core.tool.Toolkit;
import java.util.List;

/**
 * @author lazycece
 * @date 2026/12/13
 */
public class EventExample {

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

        StringBuilder accumulated = new StringBuilder();
        agent.streamEvents("今天天气怎么样？", ctx)
                .doOnNext(event -> {
                    if (event instanceof AgentStartEvent start) {
                        System.out.println("[start replyId=" + start.getReplyId() + "]");
                    } else if (event instanceof TextBlockDeltaEvent delta) {
                        accumulated.append(delta.getDelta());
                        System.out.println("[Delta] " + delta.getDelta());

                    } else if (event instanceof ToolCallStartEvent tc) {
                        System.out.println("[tool] " + tc.getToolCallName());
                    } else if (event instanceof ToolResultEndEvent end) {
                        System.out.println("[tool result state=" + end.getState() + "]");
                    } else if (event instanceof AgentEndEvent end) {
                        System.out.println("\n[end] full text:\n" + accumulated);
                    }
                })
                .blockLast();

    }
}
