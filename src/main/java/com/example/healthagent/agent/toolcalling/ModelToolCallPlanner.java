package com.example.healthagent.agent.toolcalling;

import com.example.healthagent.agent.tool.registry.AgentToolDefinition;
import com.example.healthagent.agent.tool.registry.AgentToolParameter;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class ModelToolCallPlanner {

    private static final Logger log = LoggerFactory.getLogger(ModelToolCallPlanner.class);
    private static final Set<String> SAFE_TOOL_NAMES = Set.of(
        "analyze_sleep_trend",
        "analyze_heart_rate_trend",
        "analyze_activity_trend",
        "analyze_spo2_trend",
        "analyze_daily_heart_rate_trend",
        "analyze_daily_spo2_trend",
        "search_health_knowledge",
        "query_long_term_memory",
        "query_topic_summary"
    );
    private static final TypeReference<ModelToolPlan> PLAN_TYPE = new TypeReference<ModelToolPlan>() {
    };

    private final ObjectProvider<ChatModel> generalChatModelProvider;
    private final ObjectMapper objectMapper;

    public ModelToolCallPlanner(
        @Qualifier("generalChatModel") ObjectProvider<ChatModel> generalChatModelProvider,
        ObjectMapper objectMapper
    ) {
        this.generalChatModelProvider = generalChatModelProvider;
        this.objectMapper = objectMapper;
    }

    public Optional<ModelToolPlan> plan(
        Long userId,
        String sessionId,
        String message,
        String topic,
        List<AgentToolDefinition> toolDefinitions
    ) {
        ChatModel chatModel = generalChatModelProvider.getIfAvailable();
        if (chatModel == null || !StringUtils.hasText(message)) {
            return Optional.empty();
        }
        List<AgentToolDefinition> safeTools = safeToolDefinitions(toolDefinitions);
        if (safeTools.isEmpty()) {
            return Optional.empty();
        }

        try {
            String reply = chatModel.chat(List.of(
                SystemMessage.systemMessage(buildSystemPrompt(safeTools)),
                UserMessage.userMessage(buildUserPrompt(userId, sessionId, message, topic))
            )).aiMessage().text();
            ModelToolPlan plan = parsePlan(reply);
            if (plan == null || !plan.isNeedTool() || !SAFE_TOOL_NAMES.contains(plan.getToolName())) {
                return Optional.empty();
            }
            plan.setArguments(normalizeArguments(plan.getArguments(), userId, sessionId, topic));
            return Optional.of(plan);
        } catch (Exception exception) {
            log.warn("Model tool planning failed: {}", exception.getMessage());
            return Optional.empty();
        }
    }

    private List<AgentToolDefinition> safeToolDefinitions(List<AgentToolDefinition> toolDefinitions) {
        if (toolDefinitions == null) {
            return List.of();
        }
        return toolDefinitions.stream()
            .filter(AgentToolDefinition::isEnabled)
            .filter(definition -> SAFE_TOOL_NAMES.contains(definition.getName()))
            .toList();
    }

    private String buildSystemPrompt(List<AgentToolDefinition> safeTools) {
        return """
            你是健康管理 Agent 的工具调用规划器。
            你只负责判断是否需要调用一个只读工具，不负责回答用户。
            规则：
            1. 只允许选择工具列表中的工具。
            2. 不要选择会创建、更新或删除数据的工具。
            3. 如果用户问题不需要工具，返回 needTool=false。
            4. 如果需要工具，只选择一个最合适的工具。
            5. 输出必须是 JSON，不要输出 markdown，不要解释。
            JSON 格式固定为：
            {
              "needTool": true,
              "toolName": "工具名",
              "arguments": {},
              "reason": "为什么需要这个工具"
            }
            可用工具：
            """ + buildToolDescription(safeTools);
    }

    private String buildToolDescription(List<AgentToolDefinition> safeTools) {
        StringBuilder builder = new StringBuilder();
        for (AgentToolDefinition definition : safeTools) {
            builder.append("\n- name: ").append(definition.getName())
                .append("\n  description: ").append(definition.getDescription())
                .append("\n  parameters:");
            if (definition.getParameters() == null || definition.getParameters().isEmpty()) {
                builder.append(" none");
            } else {
                for (AgentToolParameter parameter : definition.getParameters()) {
                    builder.append("\n    - ")
                        .append(parameter.getName())
                        .append(" (")
                        .append(parameter.getType())
                        .append(parameter.isRequired() ? ", required" : ", optional")
                        .append("): ")
                        .append(parameter.getDescription());
                }
            }
        }
        return builder.toString();
    }

    private String buildUserPrompt(Long userId, String sessionId, String message, String topic) {
        return """
            当前用户信息：
            - userId: %s
            - sessionId: %s
            - topic: %s

            用户问题：
            %s

            请判断是否需要工具。
            """.formatted(
            userId == null ? "null" : userId,
            StringUtils.hasText(sessionId) ? sessionId : "null",
            StringUtils.hasText(topic) ? topic : "unknown",
            message
        );
    }

    private ModelToolPlan parsePlan(String reply) {
        if (!StringUtils.hasText(reply)) {
            return null;
        }
        try {
            return objectMapper.readValue(stripCodeFence(reply.trim()), PLAN_TYPE);
        } catch (Exception exception) {
            log.warn("Failed to parse model tool plan: {}", exception.getMessage());
            return null;
        }
    }

    private String stripCodeFence(String text) {
        if (text.startsWith("```")) {
            int firstLineBreak = text.indexOf('\n');
            int lastFence = text.lastIndexOf("```");
            if (firstLineBreak > 0 && lastFence > firstLineBreak) {
                return text.substring(firstLineBreak + 1, lastFence).trim();
            }
        }
        return text;
    }

    private Map<String, Object> normalizeArguments(Map<String, Object> rawArguments, Long userId, String sessionId, String topic) {
        Map<String, Object> arguments = new LinkedHashMap<>();
        if (rawArguments != null) {
            arguments.putAll(rawArguments);
        }
        if (userId != null && !arguments.containsKey("userId")) {
            arguments.put("userId", userId);
        }
        if (StringUtils.hasText(sessionId) && !arguments.containsKey("sessionId")) {
            arguments.put("sessionId", sessionId);
        }
        if (StringUtils.hasText(topic) && !arguments.containsKey("topic")) {
            arguments.put("topic", topic);
        }
        return arguments;
    }
}
