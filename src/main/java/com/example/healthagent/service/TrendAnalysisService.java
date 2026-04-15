package com.example.healthagent.service;

import com.example.healthagent.dto.analysis.TrendAnalysisQueryRequest;
import com.example.healthagent.vo.analysis.TrendAnalysisVO;

public interface TrendAnalysisService {

    TrendAnalysisVO analyzeTrend(TrendAnalysisQueryRequest request);

    TrendAnalysisVO analyzeSleepTrend(Long userId, Integer days);

    TrendAnalysisVO analyzeHeartRateTrend(Long userId, Integer days);

    TrendAnalysisVO analyzeActivityTrend(Long userId, Integer days);

    TrendAnalysisVO analyzeSpo2Trend(Long userId, Integer days);

    TrendAnalysisVO analyzeDailyHeartRateDetailTrend(Long userId);

    TrendAnalysisVO analyzeDailySpo2DetailTrend(Long userId);
}
