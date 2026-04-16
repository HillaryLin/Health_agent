package com.example.healthagent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.example.healthagent.agent.tool.registry.AgentToolDefinition;
import com.example.healthagent.agent.tool.registry.AgentToolParameter;
import com.example.healthagent.agent.toolcalling.ModelToolCallPlanner;
import com.example.healthagent.agent.toolcalling.ModelToolPlan;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.response.ChatResponse;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

@ExtendWith(MockitoExtension.class)
class ModelToolCallPlannerTests {

    @Mock
    private ObjectProvider<ChatModel> generalChatModelProvider;

    private ModelToolCallPlanner planner;

    @BeforeEach
    void setUp() {
        planner = new ModelToolCallPlanner(generalChatModelProvider, new ObjectMapper());
    }

    @Test
    void shouldParseSafeToolCallPlanFromModelJson() {
        when(generalChatModelProvider.getIfAvailable()).thenReturn(new ChatModel() {
            @Override
            public ChatResponse chat(List<ChatMessage> messages) {
                String systemText = messages.stream()
                    .filter(SystemMessage.class::isInstance)
                    .map(SystemMessage.class::cast)
                    .map(SystemMessage::text)
                    .findFirst()
                    .orElse("");
                String userText = messages.stream()
                    .filter(UserMessage.class::isInstance)
                    .map(UserMessage.class::cast)
                    .map(UserMessage::singleText)
                    .findFirst()
                    .orElse("");
                String reply = systemText.contains("analyze_sleep_trend")
                    && !systemText.contains("create_reminder_task")
                    && userText.contains("userId: 1")
                    ? """
                    {
                      "needTool": true,
                      "toolName": "analyze_sleep_trend",
                      "arguments": {"days": 7},
                      "reason": "用户询问睡眠趋势"
                    }
                    """
                    : "{\"needTool\":false}";
                return ChatResponse.builder()
                    .aiMessage(AiMessage.from(reply))
                    .build();
            }
        });

        Optional<ModelToolPlan> plan = planner.plan(
            1L,
            "session-1",
            "结合我的数据看看睡眠怎么样",
            "sleep",
            List.of(
                tool("analyze_sleep_trend", "分析睡眠趋势"),
                tool("create_reminder_task", "创建提醒任务")
            )
        );

        assertThat(plan).isPresent();
        assertThat(plan.orElseThrow().getToolName()).isEqualTo("analyze_sleep_trend");
        assertThat(plan.orElseThrow().getArguments()).containsEntry("userId", 1L);
        assertThat(plan.orElseThrow().getArguments()).containsEntry("sessionId", "session-1");
        assertThat(plan.orElseThrow().getArguments()).containsEntry("topic", "sleep");
    }

    @Test
    void shouldIgnoreUnsafeToolPlan() {
        when(generalChatModelProvider.getIfAvailable()).thenReturn(new ChatModel() {
            @Override
            public ChatResponse chat(List<ChatMessage> messages) {
                return ChatResponse.builder()
                    .aiMessage(AiMessage.from("""
                    {
                      "needTool": true,
                      "toolName": "create_reminder_task",
                      "arguments": {"userId": 1},
                      "reason": "用户想创建提醒"
                    }
                    """))
                    .build();
            }
        });

        Optional<ModelToolPlan> plan = planner.plan(
            1L,
            "session-1",
            "帮我创建提醒",
            "sleep",
            List.of(tool("create_reminder_task", "创建提醒任务"))
        );

        assertThat(plan).isEmpty();
    }

    private AgentToolDefinition tool(String name, String description) {
        return AgentToolDefinition.builder()
            .name(name)
            .description(description)
            .enabled(true)
            .parameters(List.of(AgentToolParameter.builder()
                .name("userId")
                .type("integer")
                .required(true)
                .build()))
            .build();
    }
}
