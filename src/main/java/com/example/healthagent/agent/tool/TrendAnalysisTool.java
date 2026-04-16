package com.example.healthagent.agent.tool;

import com.example.healthagent.vo.analysis.TrendAnalysisVO;

public interface TrendAnalysisTool {

    TrendAnalysisVO analyzeSleepTrend(Long userId, int days);

    TrendAnalysisVO analyzeHeartRateTrend(Long userId, int days);

    TrendAnalysisVO analyzeActivityTrend(Long userId, int days);

    TrendAnalysisVO analyzeSpo2Trend(Long userId, int days);

    TrendAnalysisVO analyzeDailyHeartRateTrend(Long userId);

    TrendAnalysisVO analyzeDailySpo2Trend(Long userId);
}
