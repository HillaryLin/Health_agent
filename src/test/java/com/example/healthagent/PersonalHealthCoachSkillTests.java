package com.example.healthagent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.example.healthagent.agent.MemoryContextBuilder;
import com.example.healthagent.agent.TaskDraftFactory;
import com.example.healthagent.agent.skill.PersonalHealthCoachSkillImpl;
import com.example.healthagent.agent.tool.MemoryTool;
import com.example.healthagent.agent.tool.RagTool;
import com.example.healthagent.agent.tool.TrendAnalysisTool;
import com.example.healthagent.entity.KnowledgeDocument;
import com.example.healthagent.memory.ShortTermConversationTurn;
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
class PersonalHealthCoachSkillTests {

    @Mock
    private TrendAnalysisTool trendAnalysisTool;

    @Mock
    private RagTool ragTool;

    @Mock
    private MemoryTool memoryTool;

    @Mock
    private ObjectProvider<ChatModel> generalChatModelProvider;

    private PersonalHealthCoachSkillImpl personalHealthCoachSkill;

    @BeforeEach
    void setUp() {
        personalHealthCoachSkill = new PersonalHealthCoachSkillImpl(
            trendAnalysisTool,
            ragTool,
            memoryTool,
            new MemoryContextBuilder(memoryTool),
            new TaskDraftFactory(),
            generalChatModelProvider
        );
    }

    @Test
    void shouldComposeTrendRagAndMemoryForSleepCoaching() {
        TrendAnalysisVO trendAnalysisVO = new TrendAnalysisVO();
        trendAnalysisVO.setSummary("最近7天平均睡眠时长6.00小时，整体呈下降趋势。");
        when(trendAnalysisTool.analyzeSleepTrend(1L, 7)).thenReturn(trendAnalysisVO);
        when(memoryTool.getLongTermMemoryContext(1L, "sleep")).thenReturn(List.of("用户长期健康目标：提升睡眠质量"));

        KnowledgeDocument document = new KnowledgeDocument();
        document.setTitle("睡眠改善建议模板");
        document.setContent("尽量固定入睡时间，减少睡前屏幕暴露。");
        when(ragTool.searchKnowledge("给我一些改善睡眠的建议", 3)).thenReturn(List.of(document));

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

                String reply = systemText.contains("趋势分析结果")
                    && systemText.contains("用户长期健康目标：提升睡眠质量")
                    && systemText.contains("睡眠改善建议模板")
                    && userText.contains("改善睡眠")
                    ? "已结合趋势、记忆和知识给出建议"
                    : "未命中";
                return ChatResponse.builder()
                    .aiMessage(AiMessage.from(reply))
                    .build();
            }
        });

        AgentChatResponseVO response = personalHealthCoachSkill.coach(
            1L,
            "session-1",
            "给我一些改善睡眠的建议",
            List.<ShortTermConversationTurn>of(),
            "sleep",
            false
        );

        assertThat(response.getIntent()).isEqualTo("health_qa");
        assertThat(response.getReply()).isEqualTo("已结合趋势、记忆和知识给出建议");
        assertThat(response.getUsedTools()).contains("analyzeSleepTrend", "searchHealthKnowledge", "queryLongTermMemory", "qwenGeneralChat");
        assertThat(response.getRecommendedTaskDraft()).isNotNull();
        assertThat(response.getRecommendedTaskDraft().getTaskType()).isEqualTo("SLEEP");
    }
}
