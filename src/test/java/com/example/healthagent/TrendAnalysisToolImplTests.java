package com.example.healthagent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.healthagent.agent.tool.TrendAnalysisToolImpl;
import com.example.healthagent.service.TrendAnalysisService;
import com.example.healthagent.vo.analysis.TrendAnalysisVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TrendAnalysisToolImplTests {

    @Mock
    private TrendAnalysisService trendAnalysisService;

    private TrendAnalysisToolImpl trendAnalysisTool;

    @BeforeEach
    void setUp() {
        trendAnalysisTool = new TrendAnalysisToolImpl(trendAnalysisService);
    }

    @Test
    void shouldDelegateSleepTrendToTrendAnalysisService() {
        TrendAnalysisVO expected = new TrendAnalysisVO();
        expected.setMetric("sleep");
        when(trendAnalysisService.analyzeSleepTrend(1L, 7)).thenReturn(expected);

        TrendAnalysisVO actual = trendAnalysisTool.analyzeSleepTrend(1L, 7);

        assertThat(actual).isSameAs(expected);
        verify(trendAnalysisService).analyzeSleepTrend(1L, 7);
    }

    @Test
    void shouldDelegateDailySpo2TrendToTrendAnalysisService() {
        TrendAnalysisVO expected = new TrendAnalysisVO();
        expected.setMetric("spo2");
        when(trendAnalysisService.analyzeDailySpo2DetailTrend(1L)).thenReturn(expected);

        TrendAnalysisVO actual = trendAnalysisTool.analyzeDailySpo2Trend(1L);

        assertThat(actual).isSameAs(expected);
        verify(trendAnalysisService).analyzeDailySpo2DetailTrend(1L);
    }
}
