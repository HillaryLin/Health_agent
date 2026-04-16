package com.example.healthagent.agent.tool;

import com.example.healthagent.service.TrendAnalysisService;
import com.example.healthagent.vo.analysis.TrendAnalysisVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TrendAnalysisToolImpl implements TrendAnalysisTool {

    private final TrendAnalysisService trendAnalysisService;

    @Override
    public TrendAnalysisVO analyzeSleepTrend(Long userId, int days) {
        return trendAnalysisService.analyzeSleepTrend(userId, days);
    }

    @Override
    public TrendAnalysisVO analyzeHeartRateTrend(Long userId, int days) {
        return trendAnalysisService.analyzeHeartRateTrend(userId, days);
    }

    @Override
    public TrendAnalysisVO analyzeActivityTrend(Long userId, int days) {
        return trendAnalysisService.analyzeActivityTrend(userId, days);
    }

    @Override
    public TrendAnalysisVO analyzeSpo2Trend(Long userId, int days) {
        return trendAnalysisService.analyzeSpo2Trend(userId, days);
    }

    @Override
    public TrendAnalysisVO analyzeDailyHeartRateTrend(Long userId) {
        return trendAnalysisService.analyzeDailyHeartRateDetailTrend(userId);
    }

    @Override
    public TrendAnalysisVO analyzeDailySpo2Trend(Long userId) {
        return trendAnalysisService.analyzeDailySpo2DetailTrend(userId);
    }
}
