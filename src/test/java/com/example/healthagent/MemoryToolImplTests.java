package com.example.healthagent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.healthagent.agent.tool.MemoryToolImpl;
import com.example.healthagent.entity.LongTermMemory;
import com.example.healthagent.memory.ShortTermConversationTurn;
import com.example.healthagent.memory.SessionMemorySummary;
import com.example.healthagent.service.LongTermMemoryService;
import com.example.healthagent.service.ShortTermMemoryService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MemoryToolImplTests {

    @Mock
    private ShortTermMemoryService shortTermMemoryService;

    @Mock
    private LongTermMemoryService longTermMemoryService;

    private MemoryToolImpl memoryTool;

    @BeforeEach
    void setUp() {
        memoryTool = new MemoryToolImpl(shortTermMemoryService, longTermMemoryService);
    }

    @Test
    void shouldDelegateRecentConversationToShortTermMemoryService() {
        when(shortTermMemoryService.getRecentConversation("session-1")).thenReturn(List.of(new ShortTermConversationTurn()));

        List<ShortTermConversationTurn> actual = memoryTool.getRecentConversation("session-1");

        assertThat(actual).hasSize(1);
        verify(shortTermMemoryService).getRecentConversation("session-1");
    }

    @Test
    void shouldDelegateConversationSummaryToShortTermMemoryService() {
        SessionMemorySummary summary = new SessionMemorySummary();
        summary.setSummary("最近讨论主题：sleep");
        when(shortTermMemoryService.getConversationSummary("session-1")).thenReturn(summary);

        SessionMemorySummary actual = memoryTool.getConversationSummary("session-1");

        assertThat(actual).isNotNull();
        assertThat(actual.getSummary()).contains("sleep");
        verify(shortTermMemoryService).getConversationSummary("session-1");
    }

    @Test
    void shouldDelegateTopicSummaryToShortTermMemoryService() {
        when(shortTermMemoryService.getTopicSummary("session-1", "sleep"))
            .thenReturn("主题 sleep 的历史摘要：用户最近持续讨论睡眠改善");

        String actual = memoryTool.getTopicSummary("session-1", "sleep");

        assertThat(actual).contains("sleep");
        verify(shortTermMemoryService).getTopicSummary("session-1", "sleep");
    }

    @Test
    void shouldBuildLongTermMemoryContext() {
        LongTermMemory goal = memory("goal", "primary_goal", "提升睡眠质量");
        LongTermMemory focus = memory("preference", "focus_metric", "sleep");
        when(longTermMemoryService.listMemories(1L)).thenReturn(List.of(goal, focus));

        List<String> actual = memoryTool.getLongTermMemoryContext(1L, "sleep");

        assertThat(actual).contains("用户长期健康目标：提升睡眠质量", "用户长期关注的指标：sleep");
    }

    private LongTermMemory memory(String type, String key, String value) {
        LongTermMemory memory = new LongTermMemory();
        memory.setMemoryType(type);
        memory.setMemoryKey(key);
        memory.setMemoryValue(value);
        return memory;
    }
}
