package com.example.healthagent.service.impl;

import com.example.healthagent.agent.AgentExecutionResult;
import com.example.healthagent.agent.AgentOrchestrator;
import com.example.healthagent.dto.agent.AgentChatRequest;
import com.example.healthagent.memory.ShortTermConversationTurn;
import com.example.healthagent.service.AgentChatService;
import com.example.healthagent.service.LongTermMemoryService;
import com.example.healthagent.service.ProfileService;
import com.example.healthagent.service.ShortTermMemoryService;
import com.example.healthagent.vo.agent.AgentChatResponseVO;
import com.example.healthagent.vo.profile.ProfileVO;
import java.util.List;
import java.util.UUID;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class AgentChatServiceImpl implements AgentChatService {

    private final AgentOrchestrator agentOrchestrator;
    private final ShortTermMemoryService shortTermMemoryService;
    private final LongTermMemoryService longTermMemoryService;
    private final ProfileService profileService;

    public AgentChatServiceImpl(
        AgentOrchestrator agentOrchestrator,
        ShortTermMemoryService shortTermMemoryService,
        LongTermMemoryService longTermMemoryService,
        ProfileService profileService
    ) {
        this.agentOrchestrator = agentOrchestrator;
        this.shortTermMemoryService = shortTermMemoryService;
        this.longTermMemoryService = longTermMemoryService;
        this.profileService = profileService;
    }

    @Override
    public AgentChatResponseVO chat(AgentChatRequest request) {
        String sessionId = resolveSessionId(request.getSessionId());
        String message = request.getMessage().trim();
        syncProfileGoalToLongTermMemory(request.getUserId());
        List<ShortTermConversationTurn> recentConversation = shortTermMemoryService.getRecentConversation(sessionId);
        AgentExecutionResult executionResult = agentOrchestrator.orchestrate(
            request.getUserId(),
            sessionId,
            message,
            recentConversation
        );
        AgentChatResponseVO response = executionResult.getResponse();
        String responseTopic = executionResult.getResponseTopic();
        persistConversationMemory(sessionId, message, response, responseTopic);
        persistLongTermMemory(request.getUserId(), message, response, responseTopic, executionResult);
        return response;
    }

    private void persistConversationMemory(
        String sessionId,
        String userMessage,
        AgentChatResponseVO response,
        String topic
    ) {
        ShortTermConversationTurn userTurn = new ShortTermConversationTurn();
        userTurn.setRole("user");
        userTurn.setIntent("user_input");
        userTurn.setTopic(topic);
        userTurn.setContent(userMessage);
        userTurn.setTimestamp(LocalDateTime.now());

        ShortTermConversationTurn assistantTurn = new ShortTermConversationTurn();
        assistantTurn.setRole("assistant");
        assistantTurn.setIntent(response.getIntent());
        assistantTurn.setTopic(topic);
        assistantTurn.setContent(response.getReply());
        assistantTurn.setTimestamp(LocalDateTime.now());

        shortTermMemoryService.appendConversationTurns(sessionId, List.of(userTurn, assistantTurn));
    }

    private void persistLongTermMemory(
        Long userId,
        String userMessage,
        AgentChatResponseVO response,
        String topic,
        AgentExecutionResult executionResult
    ) {
        if (userId == null || response == null) {
            return;
        }
        if (StringUtils.hasText(topic) && "trend_analysis".equals(response.getIntent()) && StringUtils.hasText(response.getReply())) {
            longTermMemoryService.upsertMemory(
                userId,
                "conclusion",
                "last_conclusion_" + topic,
                response.getReply(),
                "agent"
            );
        }

        String focusMetric = detectFocusMetricPreference(userMessage, executionResult);
        if (StringUtils.hasText(focusMetric)) {
            longTermMemoryService.upsertMemory(
                userId,
                "preference",
                "focus_metric",
                focusMetric,
                "user"
            );
        }
    }

    private void syncProfileGoalToLongTermMemory(Long userId) {
        if (userId == null || StringUtils.hasText(longTermMemoryService.getMemoryValue(userId, "primary_goal"))) {
            return;
        }
        ProfileVO profile = profileService.getProfile(userId);
        if (profile == null || !StringUtils.hasText(profile.getHealthGoal())) {
            return;
        }
        longTermMemoryService.upsertMemory(
            userId,
            "goal",
            "primary_goal",
            profile.getHealthGoal(),
            "profile"
        );
    }

    private String detectFocusMetricPreference(String message, AgentExecutionResult executionResult) {
        if (!StringUtils.hasText(message)) {
            return null;
        }
        if (!(message.contains("更关注") || message.contains("主要关注") || message.contains("重点关注"))) {
            return null;
        }
        String metric = executionResult == null || executionResult.getIntentContext() == null
            ? null
            : executionResult.getIntentContext().getMetric();
        if (metric == null) {
            return null;
        }
        return switch (metric) {
            case "sleep" -> "sleep";
            case "heart_rate" -> "heart_rate";
            case "activity" -> "activity";
            case "spo2" -> "spo2";
            default -> null;
        };
    }

    private String resolveSessionId(String sessionId) {
        if (StringUtils.hasText(sessionId)) {
            return sessionId;
        }
        return UUID.randomUUID().toString();
    }
}
