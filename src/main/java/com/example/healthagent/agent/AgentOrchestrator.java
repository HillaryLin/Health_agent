package com.example.healthagent.agent;

import com.example.healthagent.agent.skill.SkillRegistry;
import com.example.healthagent.memory.ShortTermConversationTurn;
import com.example.healthagent.vo.agent.AgentChatResponseVO;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@RequiredArgsConstructor
public class AgentOrchestrator {

    private final IntentClassifier intentClassifier;
    private final TrendQueryHandler trendQueryHandler;
    private final ReminderHandler reminderHandler;
    private final HealthQaHandler healthQaHandler;
    private final SkillRegistry skillRegistry;

    public AgentExecutionResult orchestrate(
        Long userId,
        String sessionId,
        String message,
        List<ShortTermConversationTurn> recentConversation
    ) {
        AgentIntentContext intentContext = intentClassifier.classify(message, recentConversation);
        AgentChatResponseVO response = route(userId, sessionId, message, recentConversation, intentContext);
        return AgentExecutionResult.builder()
            .intentContext(intentContext)
            .response(response)
            .responseTopic(resolveResponseTopic(message, response, intentContext.getTopic()))
            .build();
    }

    private AgentChatResponseVO route(
        Long userId,
        String sessionId,
        String message,
        List<ShortTermConversationTurn> recentConversation,
        AgentIntentContext intentContext
    ) {
        if ("reminder_create".equals(intentContext.getIntent())) {
            return reminderHandler.handle(userId, sessionId, message);
        }
        if ("trend_analysis".equals(intentContext.getIntent())) {
            return trendQueryHandler.handle(userId, sessionId, intentContext);
        }
        if (intentContext.isFollowUp()) {
            return healthQaHandler.handleFollowUp(
                userId,
                sessionId,
                message,
                recentConversation,
                intentContext.getTopic()
            );
        }
        return healthQaHandler.handleGeneral(
            userId,
            sessionId,
            message,
            recentConversation,
            intentContext.getTopic()
        );
    }

    private String resolveResponseTopic(String userMessage, AgentChatResponseVO response, String promptTopic) {
        if (StringUtils.hasText(promptTopic)) {
            return promptTopic;
        }

        if ("trend_analysis".equals(response.getIntent()) && !response.getUsedTools().isEmpty()) {
            return switch (response.getUsedTools().get(0)) {
                case "analyzeSleepTrend" -> "sleep";
                case "analyzeHeartRateTrend", "analyzeDailyHeartRateDetailTrend" -> "heart_rate";
                case "analyzeActivityTrend" -> "activity";
                case "analyzeSpo2Trend", "analyzeDailySpo2DetailTrend" -> "spo2";
                default -> intentClassifier.detectConversationTopic(userMessage);
            };
        }

        if ("reminder_create".equals(response.getIntent())) {
            return reminderHandler.detectReminderTopic(userMessage);
        }

        return skillRegistry.findSupportingSkill(response.getIntent(), promptTopic)
            .map(skill -> promptTopic)
            .filter(StringUtils::hasText)
            .orElseGet(() -> intentClassifier.detectConversationTopic(userMessage));
    }
}
