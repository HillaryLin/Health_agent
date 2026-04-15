package com.example.healthagent.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.healthagent.entity.LongTermMemory;
import com.example.healthagent.mapper.LongTermMemoryMapper;
import com.example.healthagent.service.LongTermMemoryService;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.util.StringUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LongTermMemoryServiceImpl implements LongTermMemoryService {

    private final LongTermMemoryMapper longTermMemoryMapper;

    @Override
    public LongTermMemory saveMemory(LongTermMemory memory) {
        LocalDateTime now = LocalDateTime.now();
        if (memory.getId() == null) {
            memory.setCreateTime(now);
            memory.setUpdateTime(now);
            longTermMemoryMapper.insert(memory);
            return memory;
        }
        memory.setUpdateTime(now);
        longTermMemoryMapper.updateById(memory);
        return memory;
    }

    @Override
    public List<LongTermMemory> listMemories(Long userId) {
        return longTermMemoryMapper.selectList(
            new LambdaQueryWrapper<LongTermMemory>()
                .eq(LongTermMemory::getUserId, userId)
                .orderByDesc(LongTermMemory::getUpdateTime)
        );
    }

    @Override
    public LongTermMemory upsertMemory(
        Long userId,
        String memoryType,
        String memoryKey,
        String memoryValue,
        String source
    ) {
        if (userId == null || !StringUtils.hasText(memoryKey) || !StringUtils.hasText(memoryValue)) {
            return null;
        }

        LongTermMemory existing = longTermMemoryMapper.selectOne(
            new LambdaQueryWrapper<LongTermMemory>()
                .eq(LongTermMemory::getUserId, userId)
                .eq(LongTermMemory::getMemoryKey, memoryKey)
                .last("limit 1")
        );

        if (existing == null) {
            LongTermMemory memory = new LongTermMemory();
            memory.setUserId(userId);
            memory.setMemoryType(memoryType);
            memory.setMemoryKey(memoryKey);
            memory.setMemoryValue(memoryValue);
            memory.setSource(source);
            return saveMemory(memory);
        }

        existing.setMemoryType(memoryType);
        existing.setMemoryValue(memoryValue);
        existing.setSource(source);
        return saveMemory(existing);
    }

    @Override
    public String getMemoryValue(Long userId, String memoryKey) {
        if (userId == null || !StringUtils.hasText(memoryKey)) {
            return null;
        }
        LongTermMemory memory = longTermMemoryMapper.selectOne(
            new LambdaQueryWrapper<LongTermMemory>()
                .eq(LongTermMemory::getUserId, userId)
                .eq(LongTermMemory::getMemoryKey, memoryKey)
                .last("limit 1")
        );
        return memory == null ? null : memory.getMemoryValue();
    }
}
