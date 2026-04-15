package com.example.healthagent.service.impl;

import com.example.healthagent.memory.ShortTermConversationTurn;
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

    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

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

            int trimStart = Math.max(0, currentTurns.size() - maxTurns);
            List<ShortTermConversationTurn> trimmedTurns = new ArrayList<>(currentTurns.subList(trimStart, currentTurns.size()));

            stringRedisTemplate.opsForValue().set(
                buildKey(sessionId),
                objectMapper.writeValueAsString(trimmedTurns),
                Duration.ofHours(ttlHours)
            );
        } catch (Exception exception) {
            log.warn("Failed to write short-term memory for session {}: {}", sessionId, exception.getMessage());
        }
    }

    private String buildKey(String sessionId) {
        return "health-agent:memory:session:" + sessionId;
    }
}
