package com.example.healthagent.memory;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class ModelBasedConversationCompressor implements ConversationMemoryCompressor {

    private static final Logger log = LoggerFactory.getLogger(ModelBasedConversationCompressor.class);

    private final ObjectProvider<ChatModel> generalChatModelProvider;
    private final ObjectMapper objectMapper;
    private final ConversationCompressor fallbackCompressor;

    public ModelBasedConversationCompressor(
        @Qualifier("generalChatModel") ObjectProvider<ChatModel> generalChatModelProvider,
        ObjectMapper objectMapper,
        ConversationCompressor fallbackCompressor
    ) {
        this.generalChatModelProvider = generalChatModelProvider;
        this.objectMapper = objectMapper;
        this.fallbackCompressor = fallbackCompressor;
    }

    @Override
    public SessionMemorySummary compress(SessionMemorySummary existingSummary, List<ShortTermConversationTurn> overflowTurns) {
        if ((existingSummary == null || !StringUtils.hasText(existingSummary.getSummary()))
            && (overflowTurns == null || overflowTurns.isEmpty())) {
            return null;
        }

        ChatModel chatModel = generalChatModelProvider.getIfAvailable();
        if (chatModel == null) {
            return fallbackCompressor.compress(existingSummary, overflowTurns);
        }

        try {
            String reply = chatModel.chat(List.of(
                SystemMessage.systemMessage(buildSystemPrompt()),
                UserMessage.userMessage(buildUserPrompt(existingSummary, overflowTurns))
            )).aiMessage().text();
            SessionMemorySummary summary = parseSummary(reply);
            if (summary == null) {
                return fallbackCompressor.compress(existingSummary, overflowTurns);
            }
            summary.setUpdatedAt(LocalDateTime.now());
            return summary;
        } catch (Exception exception) {
            log.warn("Model-based conversation compression failed: {}", exception.getMessage());
            return fallbackCompressor.compress(existingSummary, overflowTurns);
        }
    }

    private String buildSystemPrompt() {
        return """
            你是一个健康管理 Agent 的会话摘要压缩器。
            请根据已有摘要和新增对话，生成结构化会话摘要。
            你的职责：
            1. 只做健康管理语境下的对话摘要，不做诊断。
            2. 只保留对后续多轮问答最有帮助的信息：
               - 最近讨论主题
               - 已形成的关键结论
               - 已给出的建议或任务
            3. 输出必须是 JSON，不要输出 markdown，不要输出解释。
            4. JSON 字段固定为：
               - summary: string
               - keyTopics: string[]
               - keyConclusions: string[]
               - recommendedActions: string[]
            5. 如果没有足够信息，字段可以为空数组，但 summary 仍需给出一句简短说明。
            """;
    }

    private String buildUserPrompt(SessionMemorySummary existingSummary, List<ShortTermConversationTurn> overflowTurns) {
        StringBuilder builder = new StringBuilder();
        builder.append("已有摘要：\n");
        if (existingSummary == null || !StringUtils.hasText(existingSummary.getSummary())) {
            builder.append("无\n");
        } else {
            builder.append(existingSummary.getSummary()).append("\n");
        }
        builder.append("\n新增需压缩的对话：");
        if (overflowTurns == null || overflowTurns.isEmpty()) {
            builder.append("\n无");
        } else {
            for (ShortTermConversationTurn turn : overflowTurns) {
                builder.append("\n- [")
                    .append(turn.getRole())
                    .append("]");
                if (StringUtils.hasText(turn.getIntent())) {
                    builder.append("(").append(turn.getIntent()).append(")");
                }
                if (StringUtils.hasText(turn.getTopic())) {
                    builder.append("{").append(turn.getTopic()).append("}");
                }
                builder.append(" ").append(turn.getContent());
            }
        }
        builder.append("\n\n请输出 JSON。");
        return builder.toString();
    }

    private SessionMemorySummary parseSummary(String reply) {
        if (!StringUtils.hasText(reply)) {
            return null;
        }
        try {
            String normalized = stripCodeFence(reply.trim());
            SessionMemorySummary parsed = objectMapper.readValue(normalized, SessionMemorySummary.class);
            parsed.setKeyTopics(nonNullList(parsed.getKeyTopics()));
            parsed.setKeyConclusions(nonNullList(parsed.getKeyConclusions()));
            parsed.setRecommendedActions(nonNullList(parsed.getRecommendedActions()));
            parsed.setTopicSummaries(nonNullMap(parsed.getTopicSummaries()));
            if (!StringUtils.hasText(parsed.getSummary())) {
                parsed.setSummary("当前没有可用的历史摘要。");
            }
            return parsed;
        } catch (Exception exception) {
            log.warn("Failed to parse model compression reply: {}", exception.getMessage());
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

    private List<String> nonNullList(List<String> values) {
        return values == null ? new ArrayList<>() : values;
    }

    private Map<String, String> nonNullMap(Map<String, String> values) {
        return values == null ? new LinkedHashMap<>() : values;
    }
}
