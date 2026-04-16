package com.example.healthagent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.example.healthagent.agent.MemoryContextBuilder;
import com.example.healthagent.agent.tool.MemoryTool;
import com.example.healthagent.memory.SessionMemorySummary;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MemoryContextBuilderTests {

    @Mock
    private MemoryTool memoryTool;

    private MemoryContextBuilder memoryContextBuilder;

    @BeforeEach
    void setUp() {
        memoryContextBuilder = new MemoryContextBuilder(memoryTool);
    }

    @Test
    void shouldIncludeConversationSummaryInSystemPrompt() {
        SessionMemorySummary summary = new SessionMemorySummary();
        summary.setSummary("最近讨论主题：sleep\n已形成的关键结论：\n- 最近7天睡眠下降");
        when(memoryTool.getConversationSummary("session-1")).thenReturn(summary);

        String systemPrompt = memoryContextBuilder.buildGeneralSystemPrompt(
            List.of(),
            List.of(),
            memoryContextBuilder.loadConversationSummary("session-1"),
            "主题 sleep 的历史摘要：用户最近持续讨论睡眠改善",
            List.of("用户长期健康目标：提升睡眠质量")
        );

        assertThat(systemPrompt).contains("历史会话摘要");
        assertThat(systemPrompt).contains("最近讨论主题：sleep");
        assertThat(systemPrompt).contains("当前主题摘要");
        assertThat(systemPrompt).contains("用户最近持续讨论睡眠改善");
        assertThat(systemPrompt).contains("用户长期健康目标：提升睡眠质量");
    }
}
