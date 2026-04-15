package com.example.healthagent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.healthagent.entity.LongTermMemory;
import com.example.healthagent.mapper.LongTermMemoryMapper;
import com.example.healthagent.service.impl.LongTermMemoryServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LongTermMemoryServiceImplTests {

    @Mock
    private LongTermMemoryMapper longTermMemoryMapper;

    @InjectMocks
    private LongTermMemoryServiceImpl longTermMemoryService;

    @Test
    void shouldUpdateExistingMemoryWhenUpsertKeyAlreadyExists() {
        LongTermMemory existing = new LongTermMemory();
        existing.setId(10L);
        existing.setUserId(1L);
        existing.setMemoryType("goal");
        existing.setMemoryKey("primary_goal");
        existing.setMemoryValue("旧目标");

        when(longTermMemoryMapper.selectOne(any())).thenReturn(existing);

        LongTermMemory result = longTermMemoryService.upsertMemory(
            1L,
            "goal",
            "primary_goal",
            "新目标",
            "agent"
        );

        assertThat(result.getId()).isEqualTo(10L);
        assertThat(result.getMemoryValue()).isEqualTo("新目标");
        assertThat(result.getSource()).isEqualTo("agent");
        verify(longTermMemoryMapper).updateById(existing);
    }
}
