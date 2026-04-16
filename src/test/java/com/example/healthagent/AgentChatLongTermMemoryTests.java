package com.example.healthagent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.healthagent.agent.AgentOrchestrator;
import com.example.healthagent.agent.HealthQaHandler;
import com.example.healthagent.agent.IntentClassifier;
import com.example.healthagent.agent.MemoryContextBuilder;
import com.example.healthagent.agent.ReminderHandler;
import com.example.healthagent.agent.TaskDraftFactory;
import com.example.healthagent.agent.TrendQueryHandler;
import com.example.healthagent.agent.skill.SkillRegistry;
import com.example.healthagent.agent.skill.PersonalHealthCoachSkillImpl;
import com.example.healthagent.agent.tool.MemoryToolImpl;
import com.example.healthagent.agent.tool.RagToolImpl;
import com.example.healthagent.agent.tool.ReminderTaskToolImpl;
import com.example.healthagent.agent.tool.TrendAnalysisToolImpl;
import com.example.healthagent.agent.toolcalling.ModelToolCallingHandler;
import com.example.healthagent.dto.agent.AgentChatRequest;
import com.example.healthagent.entity.LongTermMemory;
import com.example.healthagent.service.LongTermMemoryService;
import com.example.healthagent.service.ProfileService;
import com.example.healthagent.service.RagService;
import com.example.healthagent.service.ReminderTaskService;
import com.example.healthagent.service.ShortTermMemoryService;
import com.example.healthagent.service.TrendAnalysisService;
import com.example.healthagent.service.impl.AgentChatServiceImpl;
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
class AgentChatLongTermMemoryTests {

    @Mock
    private TrendAnalysisService trendAnalysisService;

    @Mock
    private ReminderTaskService reminderTaskService;

    @Mock
    private RagService ragService;

    @Mock
    private ShortTermMemoryService shortTermMemoryService;

    @Mock
    private LongTermMemoryService longTermMemoryService;

    @Mock
    private ProfileService profileService;

    @Mock
    private ObjectProvider<ChatModel> generalChatModelProvider;

    @Mock
    private ModelToolCallingHandler modelToolCallingHandler;

    private AgentChatServiceImpl agentChatService;

    @BeforeEach
    void setUp() {
        IntentClassifier intentClassifier = new IntentClassifier();
        TaskDraftFactory taskDraftFactory = new TaskDraftFactory();
        MemoryToolImpl memoryTool = new MemoryToolImpl(shortTermMemoryService, longTermMemoryService);
        TrendAnalysisToolImpl trendAnalysisTool = new TrendAnalysisToolImpl(trendAnalysisService);
        RagToolImpl ragTool = new RagToolImpl(ragService);
        ReminderTaskToolImpl reminderTaskTool = new ReminderTaskToolImpl(reminderTaskService);
        PersonalHealthCoachSkillImpl personalHealthCoachSkill = new PersonalHealthCoachSkillImpl(
            trendAnalysisTool,
            ragTool,
            memoryTool,
            new MemoryContextBuilder(memoryTool),
            taskDraftFactory,
            generalChatModelProvider
        );
        TrendQueryHandler trendQueryHandler = new TrendQueryHandler(trendAnalysisTool, taskDraftFactory);
        ReminderHandler reminderHandler = new ReminderHandler(reminderTaskTool);
        HealthQaHandler healthQaHandler = new HealthQaHandler(
            ragTool,
            new MemoryContextBuilder(memoryTool),
            intentClassifier,
            taskDraftFactory,
            personalHealthCoachSkill,
            modelToolCallingHandler,
            generalChatModelProvider
        );
        agentChatService = new AgentChatServiceImpl(
            new AgentOrchestrator(
                intentClassifier,
                trendQueryHandler,
                reminderHandler,
                healthQaHandler,
                new SkillRegistry(List.of(personalHealthCoachSkill))
            ),
            shortTermMemoryService,
            longTermMemoryService,
            profileService
        );
        when(shortTermMemoryService.getRecentConversation("session-ltm")).thenReturn(List.of());
        doNothing().when(shortTermMemoryService).appendConversationTurns(anyString(), anyList());
    }

    @Test
    void shouldIncludeLongTermMemoryContextForGeneralHealthQa() {
        when(longTermMemoryService.getMemoryValue(1L, "primary_goal")).thenReturn("提升睡眠质量");
        when(longTermMemoryService.listMemories(1L)).thenReturn(List.of(
            memory("goal", "primary_goal", "提升睡眠质量"),
            memory("preference", "preferred_summary_style", "偏好简洁、可执行的总结风格"),
            memory("preference", "focus_metric", "sleep")
        ));
        when(trendAnalysisService.analyzeSleepTrend(1L, 7)).thenReturn(new TrendAnalysisVO());
        when(generalChatModelProvider.getIfAvailable()).thenReturn(new ChatModel() {
            @Override
            public ChatResponse chat(List<ChatMessage> messages) {
                return buildReply(messages);
            }
        });

        AgentChatRequest request = new AgentChatRequest();
        request.setUserId(1L);
        request.setSessionId("session-ltm");
        request.setMessage("给我一些改善睡眠的建议");

        AgentChatResponseVO response = agentChatService.chat(request);

        assertThat(response.getIntent()).isEqualTo("health_qa");
        assertThat(response.getReply()).isEqualTo("已结合长期记忆回答");
        assertThat(response.getRecommendedTaskDraft()).isNotNull();
        assertThat(response.getRecommendedTaskDraft().getTaskType()).isEqualTo("SLEEP");
        assertThat(response.getRecommendedTaskDraft().getTriggerTime()).isEqualTo("23:00");
    }

    @Test
    void shouldPersistTrendConclusionAsLongTermMemory() {
        TrendAnalysisVO trendAnalysisVO = new TrendAnalysisVO();
        trendAnalysisVO.setMetric("sleep");
        trendAnalysisVO.setDays(7);
        trendAnalysisVO.setTrend("down");
        trendAnalysisVO.setSummary("最近7天平均睡眠时长6.00小时，存在4天睡眠不足，整体呈下降趋势。");

        when(longTermMemoryService.getMemoryValue(1L, "primary_goal")).thenReturn("提升睡眠质量");
        when(trendAnalysisService.analyzeSleepTrend(1L, 7)).thenReturn(trendAnalysisVO);

        AgentChatRequest request = new AgentChatRequest();
        request.setUserId(1L);
        request.setSessionId("session-ltm");
        request.setMessage("我最近睡眠怎么样");

        AgentChatResponseVO response = agentChatService.chat(request);

        assertThat(response.getIntent()).isEqualTo("trend_analysis");
        assertThat(response.getRecommendedTaskDraft()).isNotNull();
        assertThat(response.getRecommendedTaskDraft().getTaskType()).isEqualTo("SLEEP");
        verify(longTermMemoryService).upsertMemory(
            1L,
            "conclusion",
            "last_conclusion_sleep",
            "最近7天平均睡眠时长6.00小时，存在4天睡眠不足，整体呈下降趋势。",
            "agent"
        );
    }

    private LongTermMemory memory(String type, String key, String value) {
        LongTermMemory memory = new LongTermMemory();
        memory.setMemoryType(type);
        memory.setMemoryKey(key);
        memory.setMemoryValue(value);
        return memory;
    }

    private ChatResponse buildReply(List<ChatMessage> messages) {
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
            && systemText.contains("用户偏好的总结风格：偏好简洁、可执行的总结风格")
            && systemText.contains("用户长期关注的指标：sleep")
            && userText.contains("改善睡眠")
            ? "已结合长期记忆回答"
            : "未命中长期记忆";

        return ChatResponse.builder()
            .aiMessage(AiMessage.from(reply))
            .build();
    }
}
