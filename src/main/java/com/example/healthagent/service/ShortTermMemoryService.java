package com.example.healthagent.service;

import com.example.healthagent.memory.ShortTermConversationTurn;
import java.util.List;

public interface ShortTermMemoryService {

    List<ShortTermConversationTurn> getRecentConversation(String sessionId);

    void appendConversationTurn(String sessionId, ShortTermConversationTurn turn);

    void appendConversationTurns(String sessionId, List<ShortTermConversationTurn> turns);
}
