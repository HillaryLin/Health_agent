package com.example.healthagent.agent.tool.registry;

import com.example.healthagent.agent.tool.MemoryTool;
import com.example.healthagent.agent.tool.RagTool;
import com.example.healthagent.agent.tool.ReminderTaskTool;
import com.example.healthagent.agent.tool.TrendAnalysisTool;
import com.example.healthagent.dto.task.ReminderTaskCreateRequest;
import com.example.healthagent.dto.task.ReminderTaskStatusUpdateRequest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class DefaultToolRegistry implements ToolRegistry {

    private final Map<String, RegisteredTool> tools = new LinkedHashMap<>();

    public DefaultToolRegistry(
        TrendAnalysisTool trendAnalysisTool,
        ReminderTaskTool reminderTaskTool,
        RagTool ragTool,
        MemoryTool memoryTool
    ) {
        registerTrendTools(trendAnalysisTool);
        registerReminderTools(reminderTaskTool);
        registerRagTools(ragTool);
        registerMemoryTools(memoryTool);
    }

    @Override
    public List<AgentToolDefinition> listTools() {
        return tools.values().stream()
            .map(RegisteredTool::definition)
            .toList();
    }

    @Override
    public Optional<AgentToolDefinition> getTool(String name) {
        if (!StringUtils.hasText(name)) {
            return Optional.empty();
        }
        RegisteredTool registeredTool = tools.get(name);
        return registeredTool == null ? Optional.empty() : Optional.of(registeredTool.definition());
    }

    @Override
    public AgentToolResult execute(AgentToolCall toolCall) {
        if (toolCall == null || !StringUtils.hasText(toolCall.getName())) {
            return AgentToolResult.failure(null, "Tool name cannot be blank");
        }
        RegisteredTool registeredTool = tools.get(toolCall.getName());
        if (registeredTool == null) {
            return AgentToolResult.failure(toolCall.getName(), "Unknown tool: " + toolCall.getName());
        }
        if (!registeredTool.definition().isEnabled()) {
            return AgentToolResult.failure(toolCall.getName(), "Tool is disabled: " + toolCall.getName());
        }
        try {
            Object result = registeredTool.executor().apply(arguments(toolCall));
            return AgentToolResult.success(toolCall.getName(), result);
        } catch (Exception exception) {
            return AgentToolResult.failure(toolCall.getName(), exception.getMessage());
        }
    }

    private void registerTrendTools(TrendAnalysisTool trendAnalysisTool) {
        register(
            "analyze_sleep_trend",
            "分析用户最近 N 条有效日数据的睡眠趋势。",
            List.of(userIdParam(), daysParam()),
            args -> trendAnalysisTool.analyzeSleepTrend(longArg(args, "userId"), intArg(args, "days", 7))
        );
        register(
            "analyze_heart_rate_trend",
            "分析用户最近 N 条有效日数据的心率趋势。",
            List.of(userIdParam(), daysParam()),
            args -> trendAnalysisTool.analyzeHeartRateTrend(longArg(args, "userId"), intArg(args, "days", 7))
        );
        register(
            "analyze_activity_trend",
            "分析用户最近 N 条有效日数据的活动量趋势。",
            List.of(userIdParam(), daysParam()),
            args -> trendAnalysisTool.analyzeActivityTrend(longArg(args, "userId"), intArg(args, "days", 7))
        );
        register(
            "analyze_spo2_trend",
            "分析用户最近 N 条有效日数据的血氧趋势。",
            List.of(userIdParam(), daysParam()),
            args -> trendAnalysisTool.analyzeSpo2Trend(longArg(args, "userId"), intArg(args, "days", 7))
        );
        register(
            "analyze_daily_heart_rate_trend",
            "分析用户最近一个有明细数据日期的日内心率趋势。",
            List.of(userIdParam()),
            args -> trendAnalysisTool.analyzeDailyHeartRateTrend(longArg(args, "userId"))
        );
        register(
            "analyze_daily_spo2_trend",
            "分析用户最近一个有明细数据日期的日内血氧趋势。",
            List.of(userIdParam()),
            args -> trendAnalysisTool.analyzeDailySpo2Trend(longArg(args, "userId"))
        );
    }

    private void registerReminderTools(ReminderTaskTool reminderTaskTool) {
        register(
            "create_reminder_task",
            "创建提醒任务。仅在用户明确要求创建提醒时使用。",
            List.of(
                userIdParam(),
                parameter("taskType", "string", "任务类型，例如 SLEEP / EXERCISE / REPORT。", true),
                parameter("content", "string", "提醒内容。", true),
                parameter("triggerTime", "string", "触发时间，例如 23:00 或完整日期时间。", true),
                parameter("repeatRule", "string", "重复规则，例如 ONCE / DAILY / WEEKLY。", true),
                parameter("source", "string", "任务来源，例如 USER / AGENT。", false),
                parameter("priority", "integer", "优先级，数字越小越普通。", false)
            ),
            args -> {
                ReminderTaskCreateRequest request = new ReminderTaskCreateRequest();
                request.setUserId(longArg(args, "userId"));
                request.setTaskType(stringArg(args, "taskType"));
                request.setContent(stringArg(args, "content"));
                request.setTriggerTime(stringArg(args, "triggerTime"));
                request.setRepeatRule(stringArg(args, "repeatRule"));
                request.setSource(optionalStringArg(args, "source", "AGENT"));
                request.setPriority(intArg(args, "priority", 1));
                return reminderTaskTool.createReminder(request);
            }
        );
        register(
            "query_reminder_tasks",
            "查询用户提醒任务列表。",
            List.of(userIdParam()),
            args -> reminderTaskTool.queryReminders(longArg(args, "userId"))
        );
        register(
            "update_reminder_status",
            "更新提醒任务状态。",
            List.of(
                parameter("taskId", "integer", "提醒任务 ID。", true),
                parameter("status", "string", "任务状态，例如 PENDING / COMPLETED / CANCELLED。", true)
            ),
            args -> {
                ReminderTaskStatusUpdateRequest request = new ReminderTaskStatusUpdateRequest();
                request.setStatus(stringArg(args, "status"));
                reminderTaskTool.updateReminderStatus(longArg(args, "taskId"), request);
                return null;
            }
        );
    }

    private void registerRagTools(RagTool ragTool) {
        register(
            "search_health_knowledge",
            "检索健康管理规则、建议模板和项目边界知识。",
            List.of(
                parameter("query", "string", "检索问题或关键词。", true),
                parameter("limit", "integer", "返回数量。", false)
            ),
            args -> ragTool.searchKnowledge(stringArg(args, "query"), intArg(args, "limit", 3))
        );
    }

    private void registerMemoryTools(MemoryTool memoryTool) {
        register(
            "query_long_term_memory",
            "查询用户长期目标、偏好、关注指标和当前主题历史结论。",
            List.of(
                userIdParam(),
                parameter("topic", "string", "当前健康主题，例如 sleep / spo2 / fatigue。", false)
            ),
            args -> memoryTool.getLongTermMemoryContext(longArg(args, "userId"), optionalStringArg(args, "topic", null))
        );
        register(
            "query_topic_summary",
            "查询当前会话中某个健康主题的短期摘要。",
            List.of(
                parameter("sessionId", "string", "会话 ID。", true),
                parameter("topic", "string", "当前健康主题，例如 sleep / spo2 / fatigue。", true)
            ),
            args -> memoryTool.getTopicSummary(stringArg(args, "sessionId"), stringArg(args, "topic"))
        );
    }

    private void register(
        String name,
        String description,
        List<AgentToolParameter> parameters,
        Function<Map<String, Object>, Object> executor
    ) {
        AgentToolDefinition definition = AgentToolDefinition.builder()
            .name(name)
            .description(description)
            .parameters(parameters)
            .enabled(true)
            .build();
        tools.put(name, new RegisteredTool(definition, executor));
    }

    private Map<String, Object> arguments(AgentToolCall toolCall) {
        return toolCall.getArguments() == null ? Map.of() : toolCall.getArguments();
    }

    private AgentToolParameter userIdParam() {
        return parameter("userId", "integer", "用户 ID。", true);
    }

    private AgentToolParameter daysParam() {
        return parameter("days", "integer", "分析天数，默认 7。", false);
    }

    private AgentToolParameter parameter(String name, String type, String description, boolean required) {
        return AgentToolParameter.builder()
            .name(name)
            .type(type)
            .description(description)
            .required(required)
            .build();
    }

    private Long longArg(Map<String, Object> args, String name) {
        Object value = args.get(name);
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value instanceof String text && StringUtils.hasText(text)) {
            return Long.parseLong(text);
        }
        throw new IllegalArgumentException("Missing required argument: " + name);
    }

    private int intArg(Map<String, Object> args, String name, int defaultValue) {
        Object value = args.get(name);
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value instanceof String text && StringUtils.hasText(text)) {
            return Integer.parseInt(text);
        }
        return defaultValue;
    }

    private String stringArg(Map<String, Object> args, String name) {
        String value = optionalStringArg(args, name, null);
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException("Missing required argument: " + name);
        }
        return value;
    }

    private String optionalStringArg(Map<String, Object> args, String name, String defaultValue) {
        Object value = args.get(name);
        if (value == null) {
            return defaultValue;
        }
        return String.valueOf(value);
    }

    private record RegisteredTool(
        AgentToolDefinition definition,
        Function<Map<String, Object>, Object> executor
    ) {
    }
}
