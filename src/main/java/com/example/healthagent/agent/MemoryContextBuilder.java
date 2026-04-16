package com.example.healthagent.agent;

import com.example.healthagent.agent.tool.MemoryTool;
import com.example.healthagent.entity.KnowledgeDocument;
import com.example.healthagent.memory.ShortTermConversationTurn;
import com.example.healthagent.memory.SessionMemorySummary;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@RequiredArgsConstructor
public class MemoryContextBuilder {

    private final MemoryTool memoryTool;

    public List<String> loadLongTermMemoryContext(Long userId, String promptTopic) {
        return memoryTool.getLongTermMemoryContext(userId, promptTopic);
    }

    public SessionMemorySummary loadConversationSummary(String sessionId) {
        return memoryTool.getConversationSummary(sessionId);
    }

    public String loadTopicSummary(String sessionId, String topic) {
        return memoryTool.getTopicSummary(sessionId, topic);
    }

    public String buildGeneralSystemPrompt(
        List<KnowledgeDocument> knowledgeDocuments,
        List<ShortTermConversationTurn> recentConversation,
        SessionMemorySummary conversationSummary,
        String topicSummary,
        List<String> longTermMemoryLines
    ) {
        return """
            你是一个个人健康管理助手，面向智能穿戴数据场景。
            你的回答要求：
            1. 使用简体中文回答，语气自然、简洁、可执行。
            2. 你的职责是健康管理辅助和健康知识科普，不要做医疗诊断，不要提供处方建议，不要冒充医生。
            3. 如果用户的问题存在明显风险或紧急情况，提醒用户尽快线下就医。
            4. 除非系统明确给出用户数据，否则不要声称你已经查看了用户最近的健康数据。
            5. 如果系统提供了知识上下文，优先依据知识上下文回答；如果上下文不足，可以结合一般健康管理常识补充，但要保持保守和清晰。
            6. 尽量给出 2 到 4 条实用建议，避免空泛。
            """ + buildLongTermMemorySection(longTermMemoryLines)
            + buildConversationSummarySection(conversationSummary)
            + buildTopicSummarySection(topicSummary)
            + buildKnowledgeSection(knowledgeDocuments)
            + buildConversationSection(recentConversation);
    }

    public String buildGeneralUserPrompt(
        String message,
        List<KnowledgeDocument> knowledgeDocuments,
        List<ShortTermConversationTurn> recentConversation,
        SessionMemorySummary conversationSummary,
        String topicSummary,
        List<String> longTermMemoryLines
    ) {
        boolean hasSummary = conversationSummary != null && StringUtils.hasText(conversationSummary.getSummary());
        boolean hasTopicSummary = StringUtils.hasText(topicSummary);
        if (knowledgeDocuments.isEmpty()) {
            if (recentConversation == null || recentConversation.isEmpty()) {
                if (longTermMemoryLines == null || longTermMemoryLines.isEmpty()) {
                    if (hasTopicSummary) {
                        return "用户当前问题：\n" + message + "\n\n请结合上面的当前主题摘要回答。";
                    }
                    if (!hasSummary) {
                        return message;
                    }
                    return "用户当前问题：\n" + message + "\n\n请结合上面的历史会话摘要回答。";
                }
                if (hasTopicSummary) {
                    return "用户当前问题：\n" + message + "\n\n请结合上面的长期记忆信息、历史会话摘要和当前主题摘要回答。";
                }
                if (hasSummary) {
                    return "用户当前问题：\n" + message + "\n\n请结合上面的长期记忆信息和历史会话摘要回答。";
                }
                return "用户当前问题：\n" + message + "\n\n请结合上面的长期记忆信息回答。";
            }
            if (hasTopicSummary) {
                return "用户当前问题：\n" + message + "\n\n请结合上面的长期记忆信息、历史会话摘要、当前主题摘要和最近对话上下文回答。";
            }
            if (hasSummary) {
                return "用户当前问题：\n" + message + "\n\n请结合上面的长期记忆信息、历史会话摘要和最近对话上下文回答。";
            }
            return "用户当前问题：\n" + message + "\n\n请结合上面的长期记忆信息和最近对话上下文回答。";
        }
        if (recentConversation == null || recentConversation.isEmpty()) {
            if (longTermMemoryLines == null || longTermMemoryLines.isEmpty()) {
                if (hasTopicSummary) {
                    return "用户问题：\n" + message + "\n\n请优先参考上面的知识上下文，并结合当前主题摘要回答。";
                }
                if (hasSummary) {
                    return "用户问题：\n" + message + "\n\n请优先参考上面的知识上下文，并结合历史会话摘要回答。";
                }
                return "用户问题：\n" + message + "\n\n请优先参考上面的知识上下文回答。";
            }
            if (hasTopicSummary) {
                return "用户问题：\n" + message + "\n\n请优先参考上面的知识上下文，并结合长期记忆信息、历史会话摘要和当前主题摘要回答。";
            }
            if (hasSummary) {
                return "用户问题：\n" + message + "\n\n请优先参考上面的知识上下文，并结合长期记忆信息和历史会话摘要回答。";
            }
            return "用户问题：\n" + message + "\n\n请优先参考上面的知识上下文，并结合长期记忆信息回答。";
        }
        if (hasTopicSummary) {
            return "用户问题：\n" + message + "\n\n请优先参考上面的知识上下文，并结合长期记忆信息、历史会话摘要、当前主题摘要和最近对话上下文回答。";
        }
        if (hasSummary) {
            return "用户问题：\n" + message + "\n\n请优先参考上面的知识上下文，并结合长期记忆信息、历史会话摘要和最近对话上下文回答。";
        }
        return "用户问题：\n" + message + "\n\n请优先参考上面的知识上下文，并结合长期记忆信息和最近对话上下文回答。";
    }

    private String buildLongTermMemorySection(List<String> longTermMemoryLines) {
        if (longTermMemoryLines == null || longTermMemoryLines.isEmpty()) {
            return "\n长期记忆：无。";
        }
        StringBuilder context = new StringBuilder("\n长期记忆：");
        for (String line : longTermMemoryLines) {
            context.append("\n- ").append(line);
        }
        return context.toString();
    }

    private String buildConversationSummarySection(SessionMemorySummary conversationSummary) {
        if (conversationSummary == null || !StringUtils.hasText(conversationSummary.getSummary())) {
            return "\n历史会话摘要：无。";
        }
        return "\n历史会话摘要：\n" + conversationSummary.getSummary();
    }

    private String buildTopicSummarySection(String topicSummary) {
        if (!StringUtils.hasText(topicSummary)) {
            return "\n当前主题摘要：无。";
        }
        return "\n当前主题摘要：\n" + topicSummary;
    }

    private String buildKnowledgeSection(List<KnowledgeDocument> knowledgeDocuments) {
        if (knowledgeDocuments.isEmpty()) {
            return "\n当前没有检索到可用知识上下文。";
        }
        StringBuilder context = new StringBuilder("\n知识上下文：");
        for (int i = 0; i < knowledgeDocuments.size(); i++) {
            KnowledgeDocument document = knowledgeDocuments.get(i);
            context.append("\n[")
                .append(i + 1)
                .append("] 标题：")
                .append(document.getTitle())
                .append("\n内容：")
                .append(document.getContent());
        }
        return context.toString();
    }

    private String buildConversationSection(List<ShortTermConversationTurn> recentConversation) {
        if (recentConversation == null || recentConversation.isEmpty()) {
            return "\n最近对话上下文：无。";
        }
        StringBuilder context = new StringBuilder("\n最近对话上下文：");
        for (ShortTermConversationTurn turn : recentConversation) {
            context.append("\n[")
                .append(turn.getRole())
                .append("]");
            if (StringUtils.hasText(turn.getIntent())) {
                context.append("(").append(turn.getIntent()).append(")");
            }
            context.append(" ")
                .append(turn.getContent());
        }
        return context.toString();
    }
}
