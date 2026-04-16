package com.example.healthagent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.example.healthagent.agent.TaskDraftFactory;
import com.example.healthagent.agent.tool.registry.AgentToolCall;
import com.example.healthagent.agent.tool.registry.AgentToolDefinition;
import com.example.healthagent.agent.tool.registry.AgentToolResult;
import com.example.healthagent.agent.tool.registry.ToolRegistry;
import com.example.healthagent.agent.toolcalling.JsonToolCallingStrategy;
import com.example.healthagent.agent.toolcalling.LangChain4jToolCallingStrategy;
import com.example.healthagent.agent.toolcalling.ModelToolCallPlanner;
import com.example.healthagent.agent.toolcalling.ModelToolCallingHandler;
import com.example.healthagent.agent.toolcalling.ModelToolPlan;
import com.example.healthagent.agent.toolcalling.ToolCallingStrategyRouter;
import com.example.healthagent.vo.agent.AgentChatResponseVO;
import com.example.healthagent.vo.analysis.TrendAnalysisVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.response.ChatResponse;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

@ExtendWith(MockitoExtension.class)
class ModelToolCallingHandlerTests {

    @Mock
    private ModelToolCallPlanner planner;

    @Mock
    private ToolRegistry toolRegistry;

    @Mock
    private ObjectProvider<ChatModel> generalChatModelProvider;

    private ModelToolCallingHandler handler;

    @BeforeEach
    void setUp() {
        JsonToolCallingStrategy jsonToolCallingStrategy = new JsonToolCallingStrategy(
            planner,
            toolRegistry,
            new TaskDraftFactory(),
            generalChatModelProvider,
            new ObjectMapper()
        );
        handler = new ModelToolCallingHandler(
            new ToolCallingStrategyRouter(
                List.of(new LangChain4jToolCallingStrategy(), jsonToolCallingStrategy),
                "json"
            )
        );
    }

    @Test
    void shouldExecuteToolAndGenerateFinalAnswer() {
        ModelToolPlan plan = new ModelToolPlan();
        plan.setNeedTool(true);
        plan.setToolName("analyze_sleep_trend");
        plan.setArguments(Map.of("userId", 1L, "days", 7));
        plan.setReason("用户询问睡眠趋势");

        TrendAnalysisVO trendAnalysisVO = new TrendAnalysisVO();
        trendAnalysisVO.setSummary("最近7天睡眠下降。");

        when(toolRegistry.listTools()).thenReturn(List.of(AgentToolDefinition.builder()
            .name("analyze_sleep_trend")
            .enabled(true)
            .build()));
        when(planner.plan(1L, "session-1", "结合我的数据看看睡眠怎么样", "sleep", toolRegistry.listTools()))
            .thenReturn(Optional.of(plan));
        when(toolRegistry.execute(AgentToolCall.builder()
            .name("analyze_sleep_trend")
            .arguments(Map.of("userId", 1L, "days", 7))
            .build()))
            .thenReturn(AgentToolResult.success("analyze_sleep_trend", trendAnalysisVO));
        when(generalChatModelProvider.getIfAvailable()).thenReturn(new ChatModel() {
            @Override
            public ChatResponse chat(List<ChatMessage> messages) {
                String userText = messages.stream()
                    .filter(UserMessage.class::isInstance)
                    .map(UserMessage.class::cast)
                    .map(UserMessage::singleText)
                    .findFirst()
                    .orElse("");
                String reply = userText.contains("工具结果 JSON")
                    && userText.contains("最近7天睡眠下降")
                    ? "已根据工具结果回答"
                    : "未命中";
                return ChatResponse.builder()
                    .aiMessage(AiMessage.from(reply))
                    .build();
            }
        });

        Optional<AgentChatResponseVO> response = handler.handle(
            1L,
            "session-1",
            "结合我的数据看看睡眠怎么样",
            "sleep",
            List.of()
        );

        assertThat(response).isPresent();
        assertThat(response.orElseThrow().getReply()).isEqualTo("已根据工具结果回答");
        assertThat(response.orElseThrow().getUsedTools())
            .containsExactly("qwenToolPlanner", "analyze_sleep_trend", "qwenToolAnswer");
    }
}
