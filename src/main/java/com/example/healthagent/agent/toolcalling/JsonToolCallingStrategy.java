package com.example.healthagent.agent.toolcalling;

import com.example.healthagent.agent.TaskDraftFactory;
import com.example.healthagent.agent.tool.registry.AgentToolCall;
import com.example.healthagent.agent.tool.registry.AgentToolResult;
import com.example.healthagent.agent.tool.registry.ToolRegistry;
import com.example.healthagent.memory.ShortTermConversationTurn;
import com.example.healthagent.vo.agent.AgentChatResponseVO;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class JsonToolCallingStrategy implements ToolCallingStrategy {

    private static final Logger log = LoggerFactory.getLogger(JsonToolCallingStrategy.class);

    private final ModelToolCallPlanner modelToolCallPlanner;
    private final ToolRegistry toolRegistry;
    private final TaskDraftFactory taskDraftFactory;
    private final ObjectProvider<ChatModel> generalChatModelProvider;
    private final ObjectMapper objectMapper;

    public JsonToolCallingStrategy(
        ModelToolCallPlanner modelToolCallPlanner,
        ToolRegistry toolRegistry,
        TaskDraftFactory taskDraftFactory,
        @Qualifier("generalChatModel") ObjectProvider<ChatModel> generalChatModelProvider,
        ObjectMapper objectMapper
    ) {
        this.modelToolCallPlanner = modelToolCallPlanner;
        this.toolRegistry = toolRegistry;
        this.taskDraftFactory = taskDraftFactory;
        this.generalChatModelProvider = generalChatModelProvider;
        this.objectMapper = objectMapper;
    }

    @Override
    public String mode() {
        return "json";
    }

    @Override
    public Optional<AgentChatResponseVO> handle(ToolCallingRequest request) {
        Optional<ModelToolPlan> optionalPlan = modelToolCallPlanner.plan(
            request.getUserId(),
            request.getSessionId(),
            request.getMessage(),
            request.getTopic(),
            toolRegistry.listTools()
        );
        if (optionalPlan.isEmpty()) {
            return Optional.empty();
        }

        ModelToolPlan plan = optionalPlan.get();
        AgentToolResult toolResult = toolRegistry.execute(AgentToolCall.builder()
            .name(plan.getToolName())
            .arguments(plan.getArguments())
            .build());
        if (!toolResult.isSuccess()) {
            log.warn("Model selected tool failed: {} -> {}", plan.getToolName(), toolResult.getErrorMessage());
            return Optional.empty();
        }

        ChatModel chatModel = generalChatModelProvider.getIfAvailable();
        if (chatModel == null) {
            return Optional.empty();
        }

        try {
            String reply = chatModel.chat(List.of(
                SystemMessage.systemMessage(buildAnswerSystemPrompt()),
                UserMessage.userMessage(buildAnswerUserPrompt(request, plan, toolResult))
            )).aiMessage().text();
            if (!StringUtils.hasText(reply)) {
                return Optional.empty();
            }

            AgentChatResponseVO response = new AgentChatResponseVO();
            response.setSessionId(request.getSessionId());
            response.setIntent("health_qa");
            response.setReply(reply.trim());
            response.setUsedTools(buildUsedTools(plan.getToolName()));
            response.setSuggestions(taskDraftFactory.buildGeneralSuggestions(request.getTopic()));
            response.setTask(null);
            response.setRecommendedTaskDraft(taskDraftFactory.buildRecommendedTaskDraft(request.getTopic()));
            return Optional.of(response);
        } catch (Exception exception) {
            log.warn("Model tool answer generation failed: {}", exception.getMessage());
            return Optional.empty();
        }
    }

    private String buildAnswerSystemPrompt() {
        return """
            你是一个基于智能穿戴数据的个人健康管理助手。
            你需要基于工具执行结果回答用户问题。
            要求：
            1. 使用简体中文。
            2. 只做健康管理辅助，不做医疗诊断。
            3. 不要输出确诊性结论。
            4. 先总结工具结果，再给 1 到 3 条可执行建议。
            5. 如果工具结果不足，要明确说明只能作为参考。
            """;
    }

    private String buildAnswerUserPrompt(ToolCallingRequest request, ModelToolPlan plan, AgentToolResult toolResult) {
        return """
            用户问题：
            %s

            工具规划原因：
            %s

            已调用工具：
            %s

            工具结果 JSON：
            %s

            最近对话上下文：
            %s

            请基于工具结果生成最终回答。
            """.formatted(
            request.getMessage(),
            StringUtils.hasText(plan.getReason()) ? plan.getReason() : "模型判断需要工具",
            plan.getToolName(),
            toJson(toolResult.getResult()),
            formatRecentConversation(request.getRecentConversation())
        );
    }

    private String toJson(Object result) {
        try {
            return objectMapper.writeValueAsString(result);
        } catch (Exception exception) {
            return String.valueOf(result);
        }
    }

    private String formatRecentConversation(List<ShortTermConversationTurn> recentConversation) {
        if (recentConversation == null || recentConversation.isEmpty()) {
            return "无";
        }
        StringBuilder builder = new StringBuilder();
        for (ShortTermConversationTurn turn : recentConversation) {
            builder.append("\n- [")
                .append(turn.getRole())
                .append("]");
            if (StringUtils.hasText(turn.getTopic())) {
                builder.append("{").append(turn.getTopic()).append("}");
            }
            builder.append(" ").append(turn.getContent());
        }
        return builder.toString();
    }

    private List<String> buildUsedTools(String toolName) {
        List<String> usedTools = new ArrayList<>();
        usedTools.add("qwenToolPlanner");
        usedTools.add(toolName);
        usedTools.add("qwenToolAnswer");
        return usedTools;
    }
}
