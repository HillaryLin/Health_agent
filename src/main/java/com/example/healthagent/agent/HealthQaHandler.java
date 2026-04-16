package com.example.healthagent.agent;

import com.example.healthagent.agent.tool.RagTool;
import com.example.healthagent.agent.skill.PersonalHealthCoachSkill;
import com.example.healthagent.agent.toolcalling.ModelToolCallingHandler;
import com.example.healthagent.entity.KnowledgeDocument;
import com.example.healthagent.memory.ShortTermConversationTurn;
import com.example.healthagent.memory.SessionMemorySummary;
import com.example.healthagent.vo.agent.AgentChatResponseVO;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class HealthQaHandler {

    private static final Logger log = LoggerFactory.getLogger(HealthQaHandler.class);

    private final RagTool ragTool;
    private final MemoryContextBuilder memoryContextBuilder;
    private final IntentClassifier intentClassifier;
    private final TaskDraftFactory taskDraftFactory;
    private final PersonalHealthCoachSkill personalHealthCoachSkill;
    private final ModelToolCallingHandler modelToolCallingHandler;
    private final ObjectProvider<ChatModel> generalChatModelProvider;

    public HealthQaHandler(
        RagTool ragTool,
        MemoryContextBuilder memoryContextBuilder,
        IntentClassifier intentClassifier,
        TaskDraftFactory taskDraftFactory,
        PersonalHealthCoachSkill personalHealthCoachSkill,
        ModelToolCallingHandler modelToolCallingHandler,
        @Qualifier("generalChatModel") ObjectProvider<ChatModel> generalChatModelProvider
    ) {
        this.ragTool = ragTool;
        this.memoryContextBuilder = memoryContextBuilder;
        this.intentClassifier = intentClassifier;
        this.taskDraftFactory = taskDraftFactory;
        this.personalHealthCoachSkill = personalHealthCoachSkill;
        this.modelToolCallingHandler = modelToolCallingHandler;
        this.generalChatModelProvider = generalChatModelProvider;
    }

    public AgentChatResponseVO handleGeneral(
        Long userId,
        String sessionId,
        String message,
        List<ShortTermConversationTurn> recentConversation,
        String promptTopic
    ) {
        String intent = intentClassifier.isAdviceOrKnowledgeIntent(message) ? "health_qa" : "general";
        if (shouldUsePersonalHealthCoach(intent, message, promptTopic, false)) {
            return personalHealthCoachSkill.coach(userId, sessionId, message, recentConversation, promptTopic, false);
        }
        if (shouldTryModelToolCalling(intent, message)) {
            var toolCallingResponse = modelToolCallingHandler.handle(
                userId,
                sessionId,
                message,
                promptTopic,
                recentConversation
            );
            if (toolCallingResponse.isPresent()) {
                return toolCallingResponse.get();
            }
        }
        List<KnowledgeDocument> knowledgeDocuments = "health_qa".equals(intent)
            ? ragTool.searchKnowledge(message, 3)
            : List.of();
        List<String> longTermMemoryLines = memoryContextBuilder.loadLongTermMemoryContext(userId, promptTopic);
        SessionMemorySummary conversationSummary = memoryContextBuilder.loadConversationSummary(sessionId);
        String topicSummary = memoryContextBuilder.loadTopicSummary(sessionId, promptTopic);
        ChatModel chatModel = generalChatModelProvider.getIfAvailable();
        if (chatModel == null) {
            return buildStaticGeneralResponse(sessionId, intent, knowledgeDocuments, promptTopic);
        }

        try {
            String reply = chatModel.chat(List.of(
                SystemMessage.systemMessage(memoryContextBuilder.buildGeneralSystemPrompt(
                    knowledgeDocuments,
                    recentConversation,
                    conversationSummary,
                    topicSummary,
                    longTermMemoryLines
                )),
                UserMessage.userMessage(memoryContextBuilder.buildGeneralUserPrompt(
                    message,
                    knowledgeDocuments,
                    recentConversation,
                    conversationSummary,
                    topicSummary,
                    longTermMemoryLines
                ))
            )).aiMessage().text();
            if (!StringUtils.hasText(reply)) {
                return buildStaticGeneralResponse(sessionId, intent, knowledgeDocuments, promptTopic);
            }

            AgentChatResponseVO response = new AgentChatResponseVO();
            response.setSessionId(sessionId);
            response.setIntent(intent);
            response.setReply(reply.trim());
            response.setUsedTools(buildGeneralUsedTools(knowledgeDocuments));
            response.setSuggestions(taskDraftFactory.buildGeneralSuggestions(promptTopic));
            response.setTask(null);
            response.setRecommendedTaskDraft(taskDraftFactory.buildRecommendedTaskDraft(promptTopic));
            return response;
        } catch (Exception exception) {
            log.warn("General chat model invocation failed: {}", exception.getMessage());
            return buildStaticGeneralResponse(sessionId, intent, knowledgeDocuments, promptTopic);
        }
    }

    public AgentChatResponseVO handleFollowUp(
        Long userId,
        String sessionId,
        String message,
        List<ShortTermConversationTurn> recentConversation,
        String followUpTopic
    ) {
        if (shouldUsePersonalHealthCoach("health_qa", message, followUpTopic, true)) {
            return personalHealthCoachSkill.coach(userId, sessionId, message, recentConversation, followUpTopic, true);
        }
        AgentChatResponseVO response = handleGeneral(
            userId,
            sessionId,
            enrichFollowUpMessage(message, followUpTopic),
            recentConversation,
            followUpTopic
        );
        if ("general".equals(response.getIntent())) {
            response.setIntent("follow_up");
        }
        return response;
    }

    private boolean shouldUsePersonalHealthCoach(String intent, String message, String topic, boolean followUp) {
        if (!"health_qa".equals(intent) && !followUp) {
            return false;
        }
        if (followUp && StringUtils.hasText(topic)) {
            return true;
        }
        return StringUtils.hasText(message) && (
            message.contains("建议")
                || message.contains("改善")
                || message.contains("怎么办")
                || message.contains("怎么做")
                || message.contains("怎么调整")
                || message.contains("接下来怎么")
                || message.contains("根据我最近情况")
        );
    }

    private boolean shouldTryModelToolCalling(String intent, String message) {
        if (!StringUtils.hasText(message)) {
            return false;
        }
        if ("health_qa".equals(intent)) {
            return true;
        }
        return message.contains("结合我的数据")
            || message.contains("结合数据")
            || message.contains("根据我的数据")
            || message.contains("我的数据");
    }

    private AgentChatResponseVO buildStaticGeneralResponse(
        String sessionId,
        String intent,
        List<KnowledgeDocument> knowledgeDocuments,
        String promptTopic
    ) {
        AgentChatResponseVO response = new AgentChatResponseVO();
        response.setSessionId(sessionId);
        response.setIntent(intent);
        response.setReply(buildStaticGeneralReply(intent, knowledgeDocuments));
        response.setUsedTools(knowledgeDocuments.isEmpty() ? List.of() : List.of("searchHealthKnowledge"));
        response.setSuggestions(taskDraftFactory.buildGeneralSuggestions(promptTopic));
        response.setTask(null);
        response.setRecommendedTaskDraft(taskDraftFactory.buildRecommendedTaskDraft(promptTopic));
        return response;
    }

    private String buildStaticGeneralReply(String intent, List<KnowledgeDocument> knowledgeDocuments) {
        if ("health_qa".equals(intent) && !knowledgeDocuments.isEmpty()) {
            StringBuilder reply = new StringBuilder("我先根据当前知识库给你一个简要参考：");
            for (KnowledgeDocument document : knowledgeDocuments) {
                reply.append("\n")
                    .append("《")
                    .append(document.getTitle())
                    .append("》：")
                    .append(document.getContent());
            }
            return reply.toString();
        }
        return "当前最小版 Agent 先支持健康趋势分析和提醒创建。健康知识问答会在模型可用时提供增强回复。你可以先问“我最近睡眠怎么样”或“提醒我每天晚上11点睡觉”。";
    }

    private List<String> buildGeneralUsedTools(List<KnowledgeDocument> knowledgeDocuments) {
        if (knowledgeDocuments.isEmpty()) {
            return List.of("qwenGeneralChat");
        }
        List<String> usedTools = new ArrayList<>();
        usedTools.add("searchHealthKnowledge");
        usedTools.add("qwenGeneralChat");
        return usedTools;
    }

    private String enrichFollowUpMessage(String message, String followUpTopic) {
        return switch (followUpTopic) {
            case "sleep" -> "用户正在延续上一轮关于睡眠的对话。当前追问：" + message + "。请围绕睡眠主题继续回答。";
            case "heart_rate" -> "用户正在延续上一轮关于心率的对话。当前追问：" + message + "。请围绕心率主题继续回答。";
            case "activity" -> "用户正在延续上一轮关于活动量的对话。当前追问：" + message + "。请围绕活动量主题继续回答。";
            case "spo2" -> "用户正在延续上一轮关于血氧的对话。当前追问：" + message + "。请围绕血氧主题继续回答。";
            case "fatigue" -> "用户正在延续上一轮关于疲劳感的对话。当前追问：" + message + "。请围绕疲劳改善建议继续回答。";
            default -> message;
        };
    }
}
