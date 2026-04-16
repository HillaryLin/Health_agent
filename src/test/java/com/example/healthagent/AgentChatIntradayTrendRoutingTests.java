package com.example.healthagent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.anyList;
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
import com.example.healthagent.service.LongTermMemoryService;
import com.example.healthagent.service.ProfileService;
import com.example.healthagent.service.RagService;
import com.example.healthagent.service.ReminderTaskService;
import com.example.healthagent.service.ShortTermMemoryService;
import com.example.healthagent.service.TrendAnalysisService;
import com.example.healthagent.service.impl.AgentChatServiceImpl;
import com.example.healthagent.vo.agent.AgentChatResponseVO;
import com.example.healthagent.vo.analysis.TrendAnalysisVO;
import dev.langchain4j.model.chat.ChatModel;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

@ExtendWith(MockitoExtension.class)
class AgentChatIntradayTrendRoutingTests {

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
        when(shortTermMemoryService.getRecentConversation("session-1")).thenReturn(List.of());
        doNothing().when(shortTermMemoryService).appendConversationTurns(anyString(), anyList());
    }

    @Test
    void shouldRouteTodaySpo2TrendQuestionToDailyDetailTrendService() {
        TrendAnalysisVO trendAnalysisVO = new TrendAnalysisVO();
        trendAnalysisVO.setMetric("spo2");
        trendAnalysisVO.setDays(1);
        trendAnalysisVO.setTrend("down");
        trendAnalysisVO.setSummary("今天共记录4条血氧明细，平均血氧94.50%，最低血氧93.00%，存在2次偏低记录，日内整体呈下降趋势。");

        when(trendAnalysisService.analyzeDailySpo2DetailTrend(1L)).thenReturn(trendAnalysisVO);

        AgentChatRequest request = new AgentChatRequest();
        request.setUserId(1L);
        request.setSessionId("session-1");
        request.setMessage("我今天一天的血氧趋势是什么样的");

        AgentChatResponseVO response = agentChatService.chat(request);

        verify(trendAnalysisService).analyzeDailySpo2DetailTrend(1L);
        assertThat(response.getIntent()).isEqualTo("trend_analysis");
        assertThat(response.getUsedTools()).containsExactly("analyzeDailySpo2DetailTrend");
        assertThat(response.getReply()).contains("今天共记录4条血氧明细");
        assertThat(response.getRecommendedTaskDraft()).isNotNull();
        assertThat(response.getRecommendedTaskDraft().getTaskType()).isEqualTo("REPORT");
        assertThat(response.getRecommendedTaskDraft().getTriggerTime()).isEqualTo("09:00");
    }
}
