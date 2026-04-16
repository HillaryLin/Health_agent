package com.example.healthagent.memory;

import java.util.List;

public interface ConversationMemoryCompressor {

    SessionMemorySummary compress(SessionMemorySummary existingSummary, List<ShortTermConversationTurn> overflowTurns);
}
