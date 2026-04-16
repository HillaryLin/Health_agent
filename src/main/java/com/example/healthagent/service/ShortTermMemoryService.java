package com.example.healthagent.service;

import com.example.healthagent.memory.ShortTermConversationTurn;
import com.example.healthagent.memory.SessionMemorySummary;
import java.util.List;

public interface ShortTermMemoryService {

    List<ShortTermConversationTurn> getRecentConversation(String sessionId);

    SessionMemorySummary getConversationSummary(String sessionId);

    String getTopicSummary(String sessionId, String topic);

    void appendConversationTurn(String sessionId, ShortTermConversationTurn turn);

    void appendConversationTurns(String sessionId, List<ShortTermConversationTurn> turns);
}
