package com.example.healthagent.agent;

import com.example.healthagent.agent.tool.TrendAnalysisTool;
import com.example.healthagent.vo.agent.AgentChatResponseVO;
import com.example.healthagent.vo.analysis.TrendAnalysisVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TrendQueryHandler {

    private final TrendAnalysisTool trendAnalysisTool;
    private final TaskDraftFactory taskDraftFactory;

    public AgentChatResponseVO handle(Long userId, String sessionId, AgentIntentContext intentContext) {
        String metric = intentContext.getMetric();
        if (metric == null) {
            AgentChatResponseVO response = new AgentChatResponseVO();
            response.setSessionId(sessionId);
            response.setIntent("trend_analysis");
            response.setReply("我识别到了趋势分析意图，但还没判断出具体指标。你可以明确说睡眠、心率、活动量或血氧。");
            response.setUsedTools(java.util.List.of());
            response.setSuggestions(java.util.List.of(
                "我最近睡眠怎么样",
                "我最近血氧正常吗",
                "提醒我每天晚上11点睡觉"
            ));
            response.setTask(null);
            response.setRecommendedTaskDraft(null);
            return response;
        }

        TrendAnalysisVO analysis;
        String usedTool;
        if (intentContext.isIntradayTrend() && ("heart_rate".equals(metric) || "spo2".equals(metric))) {
            analysis = switch (metric) {
                case "heart_rate" -> trendAnalysisTool.analyzeDailyHeartRateTrend(userId);
                case "spo2" -> trendAnalysisTool.analyzeDailySpo2Trend(userId);
                default -> trendAnalysisTool.analyzeSpo2Trend(userId, intentContext.getDays());
            };
            usedTool = "heart_rate".equals(metric) ? "analyzeDailyHeartRateDetailTrend" : "analyzeDailySpo2DetailTrend";
        } else {
            int days = intentContext.getDays();
            analysis = switch (metric) {
                case "sleep" -> trendAnalysisTool.analyzeSleepTrend(userId, days);
                case "heart_rate" -> trendAnalysisTool.analyzeHeartRateTrend(userId, days);
                case "activity" -> trendAnalysisTool.analyzeActivityTrend(userId, days);
                case "spo2" -> trendAnalysisTool.analyzeSpo2Trend(userId, days);
                default -> trendAnalysisTool.analyzeSleepTrend(userId, days);
            };
            usedTool = resolveTrendTool(metric);
        }

        AgentChatResponseVO response = new AgentChatResponseVO();
        response.setSessionId(sessionId);
        response.setIntent("trend_analysis");
        response.setReply(analysis.getSummary());
        response.setUsedTools(java.util.List.of(usedTool));
        response.setSuggestions(taskDraftFactory.buildTrendSuggestions(metric));
        response.setTask(null);
        response.setRecommendedTaskDraft(taskDraftFactory.buildRecommendedTaskDraft(metric));
        return response;
    }

    private String resolveTrendTool(String metric) {
        return switch (metric) {
            case "sleep" -> "analyzeSleepTrend";
            case "heart_rate" -> "analyzeHeartRateTrend";
            case "activity" -> "analyzeActivityTrend";
            case "spo2" -> "analyzeSpo2Trend";
            default -> "analyzeTrend";
        };
    }
}
