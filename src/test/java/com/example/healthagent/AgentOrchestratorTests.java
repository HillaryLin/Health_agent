package com.example.healthagent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.healthagent.agent.AgentExecutionResult;
import com.example.healthagent.agent.AgentOrchestrator;
import com.example.healthagent.agent.HealthQaHandler;
import com.example.healthagent.agent.IntentClassifier;
import com.example.healthagent.agent.ReminderHandler;
import com.example.healthagent.agent.TrendQueryHandler;
import com.example.healthagent.agent.skill.SkillRegistry;
import com.example.healthagent.vo.agent.AgentChatResponseVO;
import com.example.healthagent.vo.analysis.TrendAnalysisVO;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AgentOrchestratorTests {

    @Mock
    private TrendQueryHandler trendQueryHandler;

    @Mock
    private ReminderHandler reminderHandler;

    @Mock
    private HealthQaHandler healthQaHandler;

    private AgentOrchestrator orchestrator;

    @BeforeEach
    void setUp() {
        orchestrator = new AgentOrchestrator(
            new IntentClassifier(),
            trendQueryHandler,
            reminderHandler,
            healthQaHandler,
            new SkillRegistry(List.of())
        );
    }

    @Test
    void shouldRouteTrendIntentToTrendHandlerAndResolveTopic() {
        AgentChatResponseVO response = new AgentChatResponseVO();
        response.setIntent("trend_analysis");
        response.setUsedTools(List.of("analyzeSleepTrend"));
        response.setReply("最近睡眠下降。");
        when(trendQueryHandler.handle(org.mockito.Mockito.eq(1L), org.mockito.Mockito.eq("session-1"), org.mockito.Mockito.any()))
            .thenReturn(response);

        AgentExecutionResult result = orchestrator.orchestrate(
            1L,
            "session-1",
            "我最近睡眠怎么样",
            List.of()
        );

        assertThat(result.getResponse()).isSameAs(response);
        assertThat(result.getIntentContext().getIntent()).isEqualTo("trend_analysis");
        assertThat(result.getResponseTopic()).isEqualTo("sleep");
        verify(trendQueryHandler).handle(org.mockito.Mockito.eq(1L), org.mockito.Mockito.eq("session-1"), org.mockito.Mockito.any());
    }

    @Test
    void shouldRouteGeneralQuestionToHealthQaHandler() {
        AgentChatResponseVO response = new AgentChatResponseVO();
        response.setIntent("general");
        response.setUsedTools(List.of());
        response.setReply("普通回答");
        when(healthQaHandler.handleGeneral(1L, "session-1", "你好", List.of(), null)).thenReturn(response);

        AgentExecutionResult result = orchestrator.orchestrate(1L, "session-1", "你好", List.of());

        assertThat(result.getResponse()).isSameAs(response);
        assertThat(result.getIntentContext().getIntent()).isEqualTo("general");
        verify(healthQaHandler).handleGeneral(1L, "session-1", "你好", List.of(), null);
    }
}
