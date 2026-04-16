package com.example.healthagent.agent.skill;

import com.example.healthagent.agent.MemoryContextBuilder;
import com.example.healthagent.agent.TaskDraftFactory;
import com.example.healthagent.agent.tool.MemoryTool;
import com.example.healthagent.agent.tool.RagTool;
import com.example.healthagent.agent.tool.TrendAnalysisTool;
import com.example.healthagent.entity.KnowledgeDocument;
import com.example.healthagent.memory.ShortTermConversationTurn;
import com.example.healthagent.memory.SessionMemorySummary;
import com.example.healthagent.vo.agent.AgentChatResponseVO;
import com.example.healthagent.vo.analysis.TrendAnalysisVO;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class PersonalHealthCoachSkillImpl implements PersonalHealthCoachSkill {

    private static final Logger log = LoggerFactory.getLogger(PersonalHealthCoachSkillImpl.class);
    private static final int DEFAULT_ANALYSIS_DAYS = 7;

    private final TrendAnalysisTool trendAnalysisTool;
    private final RagTool ragTool;
    private final MemoryTool memoryTool;
    private final MemoryContextBuilder memoryContextBuilder;
    private final TaskDraftFactory taskDraftFactory;
    private final ObjectProvider<ChatModel> generalChatModelProvider;

    public PersonalHealthCoachSkillImpl(
        TrendAnalysisTool trendAnalysisTool,
        RagTool ragTool,
        MemoryTool memoryTool,
        MemoryContextBuilder memoryContextBuilder,
        TaskDraftFactory taskDraftFactory,
        @Qualifier("generalChatModel") ObjectProvider<ChatModel> generalChatModelProvider
    ) {
        this.trendAnalysisTool = trendAnalysisTool;
        this.ragTool = ragTool;
        this.memoryTool = memoryTool;
        this.memoryContextBuilder = memoryContextBuilder;
        this.taskDraftFactory = taskDraftFactory;
        this.generalChatModelProvider = generalChatModelProvider;
    }

    @Override
    public AgentChatResponseVO coach(
        Long userId,
        String sessionId,
        String message,
        List<ShortTermConversationTurn> recentConversation,
        String promptTopic,
        boolean followUp
    ) {
        String topic = resolveCoachTopic(userId, promptTopic);
        String draftTopic = normalizeDraftTopic(topic);
        TrendAnalysisVO trendAnalysis = buildTrendAnalysis(userId, draftTopic);
        List<KnowledgeDocument> knowledgeDocuments = ragTool.searchKnowledge(buildKnowledgeQuery(message, topic), 3);
        List<String> longTermMemoryLines = memoryTool.getLongTermMemoryContext(userId, draftTopic);
        SessionMemorySummary conversationSummary = memoryTool.getConversationSummary(sessionId);
        String topicSummary = memoryTool.getTopicSummary(sessionId, draftTopic);
        List<String> usedTools = buildUsedTools(draftTopic, trendAnalysis, knowledgeDocuments, longTermMemoryLines);
        String promptMessage = followUp ? enrichFollowUpPrompt(message, topic) : message;

        ChatModel chatModel = generalChatModelProvider.getIfAvailable();
        String reply;
        if (chatModel == null) {
            reply = buildStaticCoachReply(topic, trendAnalysis, knowledgeDocuments, followUp);
        } else {
            try {
                reply = chatModel.chat(List.of(
                    SystemMessage.systemMessage(buildCoachSystemPrompt(
                        topic,
                        trendAnalysis,
                        knowledgeDocuments,
                        recentConversation,
                        conversationSummary,
                        topicSummary,
                        longTermMemoryLines
                    )),
                    UserMessage.userMessage(memoryContextBuilder.buildGeneralUserPrompt(
                        promptMessage,
                        knowledgeDocuments,
                        recentConversation,
                        conversationSummary,
                        topicSummary,
                        longTermMemoryLines
                    ))
                )).aiMessage().text();
                if (!StringUtils.hasText(reply)) {
                    reply = buildStaticCoachReply(topic, trendAnalysis, knowledgeDocuments, followUp);
                } else {
                    reply = reply.trim();
                }
            } catch (Exception exception) {
                log.warn("Personal health coach model invocation failed: {}", exception.getMessage());
                reply = buildStaticCoachReply(topic, trendAnalysis, knowledgeDocuments, followUp);
            }
        }

        AgentChatResponseVO response = new AgentChatResponseVO();
        response.setSessionId(sessionId);
        response.setIntent(followUp && !isAdviceLikeMessage(message) ? "follow_up" : "health_qa");
        response.setReply(reply);
        response.setUsedTools(usedTools);
        response.setSuggestions(taskDraftFactory.buildGeneralSuggestions(draftTopic));
        response.setTask(null);
        response.setRecommendedTaskDraft(taskDraftFactory.buildRecommendedTaskDraft(draftTopic));
        return response;
    }

    private String resolveCoachTopic(Long userId, String promptTopic) {
        if (StringUtils.hasText(promptTopic)) {
            return promptTopic;
        }
        String focusMetric = memoryTool.getMemoryValue(userId, "focus_metric");
        if (StringUtils.hasText(focusMetric)) {
            return focusMetric;
        }
        return "sleep";
    }

    private String normalizeDraftTopic(String topic) {
        if (!StringUtils.hasText(topic)) {
            return "sleep";
        }
        return switch (topic) {
            case "sleep", "heart_rate", "activity", "spo2" -> topic;
            case "fatigue" -> "sleep";
            default -> topic;
        };
    }

    private TrendAnalysisVO buildTrendAnalysis(Long userId, String topic) {
        if (userId == null || !StringUtils.hasText(topic)) {
            return null;
        }
        return switch (topic) {
            case "sleep" -> trendAnalysisTool.analyzeSleepTrend(userId, DEFAULT_ANALYSIS_DAYS);
            case "heart_rate" -> trendAnalysisTool.analyzeHeartRateTrend(userId, DEFAULT_ANALYSIS_DAYS);
            case "activity" -> trendAnalysisTool.analyzeActivityTrend(userId, DEFAULT_ANALYSIS_DAYS);
            case "spo2" -> trendAnalysisTool.analyzeSpo2Trend(userId, DEFAULT_ANALYSIS_DAYS);
            default -> null;
        };
    }

    private String buildKnowledgeQuery(String message, String topic) {
        if (StringUtils.hasText(message) && message.length() >= 4) {
            return message;
        }
        if (!StringUtils.hasText(topic)) {
            return "健康管理建议";
        }
        return switch (topic) {
            case "sleep" -> "睡眠改善建议";
            case "heart_rate" -> "心率管理建议";
            case "activity" -> "活动量不足建议";
            case "spo2" -> "血氧偏低建议";
            case "fatigue" -> "疲劳改善建议";
            default -> topic + " 健康管理建议";
        };
    }

    private List<String> buildUsedTools(
        String topic,
        TrendAnalysisVO trendAnalysis,
        List<KnowledgeDocument> knowledgeDocuments,
        List<String> longTermMemoryLines
    ) {
        List<String> usedTools = new ArrayList<>();
        if (trendAnalysis != null) {
            usedTools.add(resolveTrendTool(topic));
        }
        if (knowledgeDocuments != null && !knowledgeDocuments.isEmpty()) {
            usedTools.add("searchHealthKnowledge");
        }
        if (longTermMemoryLines != null && !longTermMemoryLines.isEmpty()) {
            usedTools.add("queryLongTermMemory");
        }
        usedTools.add("qwenGeneralChat");
        return usedTools;
    }

    private String resolveTrendTool(String topic) {
        return switch (topic) {
            case "sleep" -> "analyzeSleepTrend";
            case "heart_rate" -> "analyzeHeartRateTrend";
            case "activity" -> "analyzeActivityTrend";
            case "spo2" -> "analyzeSpo2Trend";
            default -> "analyzeTrend";
        };
    }

    private String enrichFollowUpPrompt(String message, String topic) {
        if (!StringUtils.hasText(topic)) {
            return "用户正在继续上一轮健康管理对话。当前追问：" + message + "。请结合最近状态继续给出具体建议。";
        }
        return switch (topic) {
            case "sleep" -> "用户正在继续上一轮关于睡眠改善的对话。当前追问：" + message + "。请结合最近睡眠状态给出具体建议。";
            case "heart_rate" -> "用户正在继续上一轮关于心率管理的对话。当前追问：" + message + "。请结合最近心率状态给出具体建议。";
            case "activity" -> "用户正在继续上一轮关于活动量改善的对话。当前追问：" + message + "。请结合最近活动量状态给出具体建议。";
            case "spo2" -> "用户正在继续上一轮关于血氧管理的对话。当前追问：" + message + "。请结合最近血氧状态给出具体建议。";
            case "fatigue" -> "用户正在继续上一轮关于疲劳改善的对话。当前追问：" + message + "。请结合最近状态给出具体建议。";
            default -> "用户正在继续上一轮健康管理对话。当前追问：" + message + "。请结合最近状态继续给出具体建议。";
        };
    }

    private String buildCoachSystemPrompt(
        String topic,
        TrendAnalysisVO trendAnalysis,
        List<KnowledgeDocument> knowledgeDocuments,
        List<ShortTermConversationTurn> recentConversation,
        SessionMemorySummary conversationSummary,
        String topicSummary,
        List<String> longTermMemoryLines
    ) {
        String trendContext = buildTrendContext(trendAnalysis);
        return """
            你是一个基于智能穿戴数据的个人健康管理助手。
            你的职责是健康管理辅助，不做医疗诊断。
            你的回答要求：
            1. 使用简体中文回答，语气自然、简洁、可执行。
            2. 优先结合趋势分析结果、长期记忆、最近对话上下文和知识上下文来生成建议。
            3. 先给一句总结，再给 2 到 4 条具体建议。
            4. 不要输出确诊性结论，不要给出疾病判断。
            5. 如果主题是血氧，只能给关注提示和生活方式建议，不做疾病推断。
            6. 如果主题不明确，就优先给出保守、通用、可执行的健康管理建议。
            当前建议主题：""" + topicLabel(topic)
            + trendContext
            + memoryContextBuilder.buildGeneralSystemPrompt(
                knowledgeDocuments,
                recentConversation,
                conversationSummary,
                topicSummary,
                longTermMemoryLines
            );
    }

    private String buildTrendContext(TrendAnalysisVO trendAnalysis) {
        if (trendAnalysis == null || !StringUtils.hasText(trendAnalysis.getSummary())) {
            return "\n当前没有可用的趋势分析结果。";
        }
        return "\n趋势分析结果：\n- " + trendAnalysis.getSummary();
    }

    private String buildStaticCoachReply(
        String topic,
        TrendAnalysisVO trendAnalysis,
        List<KnowledgeDocument> knowledgeDocuments,
        boolean followUp
    ) {
        StringBuilder reply = new StringBuilder();
        if (followUp) {
            reply.append("结合你上一轮提到的情况，");
        } else {
            reply.append("结合你最近的情况，");
        }
        if (trendAnalysis != null && StringUtils.hasText(trendAnalysis.getSummary())) {
            reply.append(trendAnalysis.getSummary());
        } else {
            reply.append("我先给你一些偏保守、可执行的健康管理建议。");
        }
        reply.append("\n可以先从这几件事开始：");
        for (String advice : buildAdviceLines(topic, knowledgeDocuments)) {
            reply.append("\n- ").append(advice);
        }
        return reply.toString();
    }

    private List<String> buildAdviceLines(String topic, List<KnowledgeDocument> knowledgeDocuments) {
        if (knowledgeDocuments != null && !knowledgeDocuments.isEmpty()) {
            List<String> lines = new ArrayList<>();
            for (KnowledgeDocument document : knowledgeDocuments) {
                if (StringUtils.hasText(document.getContent())) {
                    String content = document.getContent().replaceAll("\\s+", " ").trim();
                    lines.add(content.length() > 48 ? content.substring(0, 48) + "..." : content);
                }
                if (lines.size() >= 3) {
                    return lines;
                }
            }
        }
        return switch (topic == null ? "" : topic) {
            case "sleep" -> List.of("尽量固定入睡和起床时间，优先保证连续作息。", "下午和晚上减少咖啡因摄入，睡前降低屏幕使用。", "先从今晚提早 15 到 30 分钟休息开始。");
            case "heart_rate" -> List.of("先观察最近是否有睡眠不足、压力偏大或恢复不充分。", "保持轻中度活动，避免连续熬夜。", "如果静息心率连续偏高，建议结合身体状态持续关注。");
            case "activity" -> List.of("先设一个容易坚持的小目标，比如每天多走 2000 到 3000 步。", "把活动拆进日常，比如饭后散步或固定晚间运动时间。", "优先建立稳定节奏，而不是偶尔高强度补课。");
            case "spo2" -> List.of("先确认佩戴是否准确，并在安静状态下重复观察。", "优先保证休息和呼吸顺畅，不要只看单次读数。", "如果连续多次偏低或伴随明显不适，及时线下就医。");
            case "fatigue" -> List.of("先优先排查最近睡眠和作息是否稳定。", "把活动量和休息节奏调整到更容易恢复的水平。", "如果疲劳持续时间较长并明显影响日常，建议线下进一步评估。");
            default -> List.of("先从规律作息、适度活动和稳定记录开始。", "优先做能持续坚持的小调整，而不是一次性做很大改变。", "把最近最在意的一个健康目标单独拿出来持续跟进。");
        };
    }

    private boolean isAdviceLikeMessage(String message) {
        return StringUtils.hasText(message) && (
            message.contains("建议")
                || message.contains("改善")
                || message.contains("怎么办")
                || message.contains("怎么做")
                || message.contains("怎么调整")
        );
    }

    private String topicLabel(String topic) {
        if (!StringUtils.hasText(topic)) {
            return "通用健康管理";
        }
        return switch (topic) {
            case "sleep" -> "睡眠";
            case "heart_rate" -> "心率";
            case "activity" -> "活动量";
            case "spo2" -> "血氧";
            case "fatigue" -> "疲劳";
            default -> topic;
        };
    }
}
