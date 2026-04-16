package com.example.healthagent.agent.tool;

import com.example.healthagent.entity.LongTermMemory;
import com.example.healthagent.memory.ShortTermConversationTurn;
import com.example.healthagent.memory.SessionMemorySummary;
import java.util.List;

public interface MemoryTool {

    List<ShortTermConversationTurn> getRecentConversation(String sessionId);

    SessionMemorySummary getConversationSummary(String sessionId);

    String getTopicSummary(String sessionId, String topic);

    void appendConversationTurns(String sessionId, List<ShortTermConversationTurn> turns);

    List<String> getLongTermMemoryContext(Long userId, String promptTopic);

    String getMemoryValue(Long userId, String memoryKey);

    LongTermMemory upsertMemory(Long userId, String memoryType, String memoryKey, String memoryValue, String source);
}
