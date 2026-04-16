package com.example.healthagent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.healthagent.agent.tool.MemoryTool;
import com.example.healthagent.agent.tool.RagTool;
import com.example.healthagent.agent.tool.ReminderTaskTool;
import com.example.healthagent.agent.tool.TrendAnalysisTool;
import com.example.healthagent.agent.tool.registry.AgentToolCall;
import com.example.healthagent.agent.tool.registry.AgentToolDefinition;
import com.example.healthagent.agent.tool.registry.AgentToolResult;
import com.example.healthagent.agent.tool.registry.DefaultToolRegistry;
import com.example.healthagent.entity.KnowledgeDocument;
import com.example.healthagent.vo.analysis.TrendAnalysisVO;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DefaultToolRegistryTests {

    @Mock
    private TrendAnalysisTool trendAnalysisTool;

    @Mock
    private ReminderTaskTool reminderTaskTool;

    @Mock
    private RagTool ragTool;

    @Mock
    private MemoryTool memoryTool;

    private DefaultToolRegistry toolRegistry;

    @BeforeEach
    void setUp() {
        toolRegistry = new DefaultToolRegistry(
            trendAnalysisTool,
            reminderTaskTool,
            ragTool,
            memoryTool
        );
    }

    @Test
    void shouldListRegisteredToolDefinitions() {
        List<AgentToolDefinition> definitions = toolRegistry.listTools();

        assertThat(definitions)
            .extracting(AgentToolDefinition::getName)
            .contains(
                "analyze_sleep_trend",
                "analyze_daily_spo2_trend",
                "create_reminder_task",
                "search_health_knowledge",
                "query_long_term_memory",
                "query_topic_summary"
            );
        assertThat(toolRegistry.getTool("analyze_sleep_trend")).isPresent();
        assertThat(toolRegistry.getTool("analyze_sleep_trend").orElseThrow().getParameters())
            .anyMatch(parameter -> "userId".equals(parameter.getName()) && parameter.isRequired());
    }

    @Test
    void shouldExecuteTrendToolByDynamicToolCall() {
        TrendAnalysisVO trendAnalysisVO = new TrendAnalysisVO();
        trendAnalysisVO.setSummary("最近7天睡眠下降。");
        when(trendAnalysisTool.analyzeSleepTrend(1L, 7)).thenReturn(trendAnalysisVO);

        AgentToolResult result = toolRegistry.execute(AgentToolCall.builder()
            .name("analyze_sleep_trend")
            .arguments(Map.of("userId", 1L, "days", 7))
            .build());

        assertThat(result.isSuccess()).isTrue();
        assertThat(result.getResult()).isSameAs(trendAnalysisVO);
        verify(trendAnalysisTool).analyzeSleepTrend(1L, 7);
    }

    @Test
    void shouldExecuteRagToolByDynamicToolCall() {
        KnowledgeDocument document = new KnowledgeDocument();
        document.setTitle("睡眠改善建议模板");
        when(ragTool.searchKnowledge("睡眠改善建议", 3)).thenReturn(List.of(document));

        AgentToolResult result = toolRegistry.execute(AgentToolCall.builder()
            .name("search_health_knowledge")
            .arguments(Map.of("query", "睡眠改善建议", "limit", 3))
            .build());

        assertThat(result.isSuccess()).isTrue();
        assertThat((List<?>) result.getResult()).hasSize(1);
        verify(ragTool).searchKnowledge("睡眠改善建议", 3);
    }

    @Test
    void shouldReturnFailureForUnknownTool() {
        AgentToolResult result = toolRegistry.execute(AgentToolCall.builder()
            .name("unknown_tool")
            .arguments(Map.of())
            .build());

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorMessage()).contains("Unknown tool");
    }
}
