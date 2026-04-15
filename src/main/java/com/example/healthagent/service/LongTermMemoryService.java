package com.example.healthagent.service;

import com.example.healthagent.entity.LongTermMemory;
import java.util.List;

public interface LongTermMemoryService {

    LongTermMemory saveMemory(LongTermMemory memory);

    List<LongTermMemory> listMemories(Long userId);

    LongTermMemory upsertMemory(Long userId, String memoryType, String memoryKey, String memoryValue, String source);

    String getMemoryValue(Long userId, String memoryKey);
}
