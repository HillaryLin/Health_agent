package com.example.healthagent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.example.healthagent.agent.HealthQaHandler;
import com.example.healthagent.agent.IntentClassifier;
import com.example.healthagent.agent.MemoryContextBuilder;
import com.example.healthagent.agent.TaskDraftFactory;
import com.example.healthagent.agent.skill.PersonalHealthCoachSkillImpl;
import com.example.healthagent.agent.tool.MemoryToolImpl;
import com.example.healthagent.agent.tool.RagToolImpl;
import com.example.healthagent.agent.tool.TrendAnalysisToolImpl;
import com.example.healthagent.agent.toolcalling.ModelToolCallingHandler;
import com.example.healthagent.entity.LongTermMemory;
import com.example.healthagent.memory.ShortTermConversationTurn;
import com.example.healthagent.service.LongTermMemoryService;
import com.example.healthagent.service.RagService;
import com.example.healthagent.service.ShortTermMemoryService;
import com.example.healthagent.service.TrendAnalysisService;
import com.example.healthagent.vo.agent.AgentChatResponseVO;
import com.example.healthagent.vo.analysis.TrendAnalysisVO;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.response.ChatResponse;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

@ExtendWith(MockitoExtension.class)
class HealthQaHandlerTests {

    @Mock
    private RagService ragService;

    @Mock
    private LongTermMemoryService longTermMemoryService;

    @Mock
    private ShortTermMemoryService shortTermMemoryService;

    @Mock
    private TrendAnalysisService trendAnalysisService;

    @Mock
    private ObjectProvider<ChatModel> generalChatModelProvider;

    @Mock
    private ModelToolCallingHandler modelToolCallingHandler;

    private HealthQaHandler healthQaHandler;

    @BeforeEach
    void setUp() {
        MemoryToolImpl memoryTool = new MemoryToolImpl(shortTermMemoryService, longTermMemoryService);
        healthQaHandler = new HealthQaHandler(
            new RagToolImpl(ragService),
            new MemoryContextBuilder(memoryTool),
            new IntentClassifier(),
            new TaskDraftFactory(),
            new PersonalHealthCoachSkillImpl(
                new TrendAnalysisToolImpl(trendAnalysisService),
                new RagToolImpl(ragService),
                memoryTool,
                new MemoryContextBuilder(memoryTool),
                new TaskDraftFactory(),
                generalChatModelProvider
            ),
            modelToolCallingHandler,
            generalChatModelProvider
        );
    }

    @Test
    void shouldHandleFollowUpWithRecentContextAndLongTermMemory() {
        when(longTermMemoryService.listMemories(1L)).thenReturn(List.of(
            memory("goal", "primary_goal", "提升睡眠质量"),
            memory("preference", "focus_metric", "sleep")
        ));
        TrendAnalysisVO trendAnalysisVO = new TrendAnalysisVO();
        trendAnalysisVO.setSummary("最近7天睡眠整体下降。");
        when(trendAnalysisService.analyzeSleepTrend(1L, 7)).thenReturn(trendAnalysisVO);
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

                String reply = systemText.contains("用户长期健康目标：提升睡眠质量")
                    && systemText.contains("[assistant](trend_analysis)")
                    && systemText.contains("趋势分析结果")
                    && userText.contains("继续上一轮关于睡眠改善的对话")
                    ? "已结合追问上下文回答"
                    : "未命中";
                return ChatResponse.builder()
                    .aiMessage(AiMessage.from(reply))
                    .build();
            }
        });

        ShortTermConversationTurn assistantTurn = new ShortTermConversationTurn();
        assistantTurn.setRole("assistant");
        assistantTurn.setIntent("trend_analysis");
        assistantTurn.setTopic("sleep");
        assistantTurn.setContent("最近7天睡眠整体下降。");

        AgentChatResponseVO response = healthQaHandler.handleFollowUp(
            1L,
            "session-1",
            "那我该怎么改善？",
            List.of(assistantTurn),
            "sleep"
        );

        assertThat(response.getIntent()).isEqualTo("health_qa");
        assertThat(response.getReply()).isEqualTo("已结合追问上下文回答");
        assertThat(response.getRecommendedTaskDraft()).isNotNull();
        assertThat(response.getRecommendedTaskDraft().getTaskType()).isEqualTo("SLEEP");
    }

    private LongTermMemory memory(String type, String key, String value) {
        LongTermMemory memory = new LongTermMemory();
        memory.setMemoryType(type);
        memory.setMemoryKey(key);
        memory.setMemoryValue(value);
        return memory;
    }
}
