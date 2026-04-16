package com.example.healthagent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.example.healthagent.agent.AgentIntentContext;
import com.example.healthagent.agent.TaskDraftFactory;
import com.example.healthagent.agent.TrendQueryHandler;
import com.example.healthagent.agent.tool.TrendAnalysisTool;
import com.example.healthagent.vo.agent.AgentChatResponseVO;
import com.example.healthagent.vo.analysis.TrendAnalysisVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TrendQueryHandlerTests {

    @Mock
    private TrendAnalysisTool trendAnalysisTool;

    private TrendQueryHandler trendQueryHandler;

    @BeforeEach
    void setUp() {
        trendQueryHandler = new TrendQueryHandler(trendAnalysisTool, new TaskDraftFactory());
    }

    @Test
    void shouldHandleSevenDaySleepTrend() {
        TrendAnalysisVO analysisVO = new TrendAnalysisVO();
        analysisVO.setSummary("最近7天平均睡眠时长6.00小时，平均深睡1.40小时，存在4天睡眠不足，整体呈下降趋势。");

        when(trendAnalysisTool.analyzeSleepTrend(1L, 7)).thenReturn(analysisVO);

        AgentIntentContext context = AgentIntentContext.builder()
            .intent("trend_analysis")
            .metric("sleep")
            .topic("sleep")
            .days(7)
            .intradayTrend(false)
            .build();

        AgentChatResponseVO response = trendQueryHandler.handle(1L, "session-1", context);

        assertThat(response.getIntent()).isEqualTo("trend_analysis");
        assertThat(response.getUsedTools()).containsExactly("analyzeSleepTrend");
        assertThat(response.getRecommendedTaskDraft()).isNotNull();
        assertThat(response.getRecommendedTaskDraft().getTaskType()).isEqualTo("SLEEP");
    }
}
