package com.example.healthagent.service.impl;

import com.example.healthagent.memory.ConversationCompressor;
import com.example.healthagent.memory.ConversationMemoryCompressor;
import com.example.healthagent.memory.ShortTermConversationTurn;
import com.example.healthagent.memory.SessionMemorySummary;
import com.example.healthagent.service.ShortTermMemoryService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class ShortTermMemoryServiceImpl implements ShortTermMemoryService {

    private static final Logger log = LoggerFactory.getLogger(ShortTermMemoryServiceImpl.class);
    private static final TypeReference<List<ShortTermConversationTurn>> TURN_LIST_TYPE =
        new TypeReference<List<ShortTermConversationTurn>>() {
        };
    private static final TypeReference<SessionMemorySummary> SUMMARY_TYPE =
        new TypeReference<SessionMemorySummary>() {
        };

    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;
    private final ConversationMemoryCompressor conversationMemoryCompressor;

    @Value("${health-agent.memory.short-term.max-turns:8}")
    private int maxTurns;

    @Value("${health-agent.memory.short-term.ttl-hours:24}")
    private long ttlHours;

    @Override
    public List<ShortTermConversationTurn> getRecentConversation(String sessionId) {
        if (!StringUtils.hasText(sessionId)) {
            return Collections.emptyList();
        }
        try {
            String rawValue = stringRedisTemplate.opsForValue().get(buildKey(sessionId));
            if (!StringUtils.hasText(rawValue)) {
                return Collections.emptyList();
            }
            return objectMapper.readValue(rawValue, TURN_LIST_TYPE);
        } catch (Exception exception) {
            log.warn("Failed to read short-term memory for session {}: {}", sessionId, exception.getMessage());
            return Collections.emptyList();
        }
    }

    @Override
    public SessionMemorySummary getConversationSummary(String sessionId) {
        if (!StringUtils.hasText(sessionId)) {
            return null;
        }
        try {
            String rawValue = stringRedisTemplate.opsForValue().get(buildSummaryKey(sessionId));
            if (!StringUtils.hasText(rawValue)) {
                return null;
            }
            return objectMapper.readValue(rawValue, SUMMARY_TYPE);
        } catch (Exception exception) {
            log.warn("Failed to read short-term summary for session {}: {}", sessionId, exception.getMessage());
            return null;
        }
    }

    @Override
    public String getTopicSummary(String sessionId, String topic) {
        if (!StringUtils.hasText(topic)) {
            return null;
        }
        SessionMemorySummary summary = getConversationSummary(sessionId);
        if (summary == null || summary.getTopicSummaries() == null) {
            return null;
        }
        return summary.getTopicSummaries().get(topic);
    }

    @Override
    public void appendConversationTurn(String sessionId, ShortTermConversationTurn turn) {
        appendConversationTurns(sessionId, List.of(turn));
    }

    @Override
    public void appendConversationTurns(String sessionId, List<ShortTermConversationTurn> turns) {
        if (!StringUtils.hasText(sessionId) || turns == null || turns.isEmpty()) {
            return;
        }

        try {
            List<ShortTermConversationTurn> currentTurns = new ArrayList<>(getRecentConversation(sessionId));
            currentTurns.addAll(turns);
            int overflowSize = Math.max(0, currentTurns.size() - maxTurns);
            List<ShortTermConversationTurn> overflowTurns = overflowSize == 0
                ? List.of()
                : new ArrayList<>(currentTurns.subList(0, overflowSize));
            List<ShortTermConversationTurn> trimmedTurns = overflowSize == 0
                ? currentTurns
                : new ArrayList<>(currentTurns.subList(overflowSize, currentTurns.size()));
            SessionMemorySummary updatedSummary = overflowTurns.isEmpty()
                ? getConversationSummary(sessionId)
                : conversationMemoryCompressor.compress(getConversationSummary(sessionId), overflowTurns);

            stringRedisTemplate.opsForValue().set(
                buildKey(sessionId),
                objectMapper.writeValueAsString(trimmedTurns),
                Duration.ofHours(ttlHours)
            );
            if (updatedSummary != null) {
                stringRedisTemplate.opsForValue().set(
                    buildSummaryKey(sessionId),
                    objectMapper.writeValueAsString(updatedSummary),
                    Duration.ofHours(ttlHours)
                );
            }
        } catch (Exception exception) {
            log.warn("Failed to write short-term memory for session {}: {}", sessionId, exception.getMessage());
        }
    }

    private String buildKey(String sessionId) {
        return "health-agent:memory:session:" + sessionId;
    }

    private String buildSummaryKey(String sessionId) {
        return "health-agent:memory:session-summary:" + sessionId;
    }
}
