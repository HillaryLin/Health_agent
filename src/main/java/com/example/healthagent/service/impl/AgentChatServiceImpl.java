package com.example.healthagent.service.impl;

import com.example.healthagent.dto.agent.AgentChatRequest;
import com.example.healthagent.dto.task.ReminderTaskCreateRequest;
import com.example.healthagent.entity.KnowledgeDocument;
import com.example.healthagent.memory.ShortTermConversationTurn;
import com.example.healthagent.service.ProfileService;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import com.example.healthagent.service.AgentChatService;
import com.example.healthagent.service.LongTermMemoryService;
import com.example.healthagent.service.RagService;
import com.example.healthagent.service.ReminderTaskService;
import com.example.healthagent.service.ShortTermMemoryService;
import com.example.healthagent.service.TrendAnalysisService;
import com.example.healthagent.vo.agent.AgentChatResponseVO;
import com.example.healthagent.vo.analysis.TrendAnalysisVO;
import com.example.healthagent.vo.profile.ProfileVO;
import com.example.healthagent.vo.task.ReminderTaskDraftVO;
import com.example.healthagent.vo.task.ReminderTaskVO;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.UUID;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class AgentChatServiceImpl implements AgentChatService {

    private static final Pattern EXPLICIT_DAYS_PATTERN = Pattern.compile("最近\\s*(\\d{1,2})\\s*天");
    private static final Pattern CLOCK_PATTERN = Pattern.compile("(?<!\\d)(\\d{1,2}):(\\d{2})(?!\\d)");
    private static final Pattern HOUR_PATTERN = Pattern.compile("(早上|上午|中午|下午|晚上|夜里|夜间)?\\s*(\\d{1,2})\\s*点\\s*(半|([0-5]?\\d)分?)?");
    private static final int DEFAULT_ANALYSIS_DAYS = 7;
    private static final String DEFAULT_REMINDER_TIME = "09:00";
    private static final Logger log = LoggerFactory.getLogger(AgentChatServiceImpl.class);

    private final TrendAnalysisService trendAnalysisService;
    private final ReminderTaskService reminderTaskService;
    private final RagService ragService;
    private final ShortTermMemoryService shortTermMemoryService;
    private final LongTermMemoryService longTermMemoryService;
    private final ProfileService profileService;
    private final ObjectProvider<ChatModel> generalChatModelProvider;

    public AgentChatServiceImpl(
        TrendAnalysisService trendAnalysisService,
        ReminderTaskService reminderTaskService,
        RagService ragService,
        ShortTermMemoryService shortTermMemoryService,
        LongTermMemoryService longTermMemoryService,
        ProfileService profileService,
        @Qualifier("generalChatModel") ObjectProvider<ChatModel> generalChatModelProvider
    ) {
        this.trendAnalysisService = trendAnalysisService;
        this.reminderTaskService = reminderTaskService;
        this.ragService = ragService;
        this.shortTermMemoryService = shortTermMemoryService;
        this.longTermMemoryService = longTermMemoryService;
        this.profileService = profileService;
        this.generalChatModelProvider = generalChatModelProvider;
    }

    @Override
    public AgentChatResponseVO chat(AgentChatRequest request) {
        String sessionId = resolveSessionId(request.getSessionId());
        String message = request.getMessage().trim();
        syncProfileGoalToLongTermMemory(request.getUserId());
        List<ShortTermConversationTurn> recentConversation = shortTermMemoryService.getRecentConversation(sessionId);
        String followUpTopic = detectFollowUpTopic(message, recentConversation);
        String promptTopic = resolvePromptTopic(message, followUpTopic);
        AgentChatResponseVO response;

        if (isReminderIntent(message)) {
            response = handleReminderIntent(request.getUserId(), sessionId, message);
        } else if (isTrendIntent(message)) {
            response = handleTrendIntent(request.getUserId(), sessionId, message);
        } else if (StringUtils.hasText(followUpTopic)) {
            response = handleFollowUpIntent(request.getUserId(), sessionId, message, recentConversation, followUpTopic);
        } else {
            response = handleGeneralIntent(request.getUserId(), sessionId, message, recentConversation, promptTopic);
        }

        String responseTopic = resolveResponseTopic(message, response, followUpTopic);
        persistConversationMemory(sessionId, message, response, responseTopic);
        persistLongTermMemory(request.getUserId(), message, response, responseTopic);
        return response;
    }

    private AgentChatResponseVO handleTrendIntent(Long userId, String sessionId, String message) {
        String metric = detectTrendMetric(message);
        if (metric == null) {
            return buildFallbackResponse(
                sessionId,
                "trend_analysis",
                "我识别到了趋势分析意图，但还没判断出具体指标。你可以明确说睡眠、心率、活动量或血氧。"
            );
        }

        TrendAnalysisVO analysis;
        String usedTool;
        if (isTodayDetailTrendIntent(message) && ("heart_rate".equals(metric) || "spo2".equals(metric))) {
            analysis = switch (metric) {
                case "heart_rate" -> trendAnalysisService.analyzeDailyHeartRateDetailTrend(userId);
                case "spo2" -> trendAnalysisService.analyzeDailySpo2DetailTrend(userId);
                default -> trendAnalysisService.analyzeSpo2Trend(userId, DEFAULT_ANALYSIS_DAYS);
            };
            usedTool = "heart_rate".equals(metric) ? "analyzeDailyHeartRateDetailTrend" : "analyzeDailySpo2DetailTrend";
        } else {
            int days = detectAnalysisDays(message);
            analysis = switch (metric) {
                case "sleep" -> trendAnalysisService.analyzeSleepTrend(userId, days);
                case "heart_rate" -> trendAnalysisService.analyzeHeartRateTrend(userId, days);
                case "activity" -> trendAnalysisService.analyzeActivityTrend(userId, days);
                case "spo2" -> trendAnalysisService.analyzeSpo2Trend(userId, days);
                default -> trendAnalysisService.analyzeSleepTrend(userId, days);
            };
            usedTool = resolveTrendTool(metric);
        }

        AgentChatResponseVO response = new AgentChatResponseVO();
        response.setSessionId(sessionId);
        response.setIntent("trend_analysis");
        response.setReply(analysis.getSummary());
        response.setUsedTools(List.of(usedTool));
        response.setSuggestions(buildTrendSuggestions(metric));
        response.setTask(null);
        response.setRecommendedTaskDraft(buildRecommendedTaskDraft(metric));
        return response;
    }

    private AgentChatResponseVO handleReminderIntent(Long userId, String sessionId, String message) {
        String taskType = detectReminderTaskType(message);
        if (taskType == null) {
            return buildFallbackResponse(
                sessionId,
                "reminder_create",
                "我可以先帮你创建睡眠、运动、服药或健康总结提醒。你可以把提醒目标说得更明确一点。"
            );
        }

        String repeatRule = detectRepeatRule(message);
        TimeParseResult timeParseResult = detectTriggerTime(message, repeatRule);
        if (!StringUtils.hasText(timeParseResult.triggerTime())) {
            return buildFallbackResponse(
                sessionId,
                "reminder_create",
                "我识别到了提醒创建意图，但还缺少明确时间。你可以说“提醒我每天晚上11点睡觉”。"
            );
        }

        ReminderTaskCreateRequest createRequest = new ReminderTaskCreateRequest();
        createRequest.setUserId(userId);
        createRequest.setTaskType(taskType);
        createRequest.setContent(buildReminderContent(taskType, message));
        createRequest.setTriggerTime(timeParseResult.triggerTime());
        createRequest.setRepeatRule(repeatRule);
        createRequest.setSource("AGENT");
        createRequest.setPriority(1);

        ReminderTaskVO task = reminderTaskService.createTask(createRequest);
        AgentChatResponseVO response = new AgentChatResponseVO();
        response.setSessionId(sessionId);
        response.setIntent("reminder_create");
        response.setReply(buildReminderReply(task, timeParseResult.defaulted()));
        response.setUsedTools(List.of("createReminderTask"));
        response.setSuggestions(List.of(
            "我最近睡眠怎么样",
            "我最近活动量够吗"
        ));
        response.setTask(task);
        response.setRecommendedTaskDraft(null);
        return response;
    }

    private AgentChatResponseVO buildFallbackResponse(String sessionId, String intent, String reply) {
        AgentChatResponseVO response = new AgentChatResponseVO();
        response.setSessionId(sessionId);
        response.setIntent(intent);
        response.setReply(reply);
        response.setUsedTools(List.of());
        response.setSuggestions(List.of(
            "我最近睡眠怎么样",
            "我最近血氧正常吗",
            "提醒我每天晚上11点睡觉"
        ));
        response.setTask(null);
        response.setRecommendedTaskDraft(null);
        return response;
    }

    private AgentChatResponseVO handleFollowUpIntent(
        Long userId,
        String sessionId,
        String message,
        List<ShortTermConversationTurn> recentConversation,
        String followUpTopic
    ) {
        AgentChatResponseVO response = handleGeneralIntent(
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

    private AgentChatResponseVO handleGeneralIntent(
        Long userId,
        String sessionId,
        String message,
        List<ShortTermConversationTurn> recentConversation,
        String promptTopic
    ) {
        String intent = isAdviceOrKnowledgeIntent(message) ? "health_qa" : "general";
        List<KnowledgeDocument> knowledgeDocuments = "health_qa".equals(intent)
            ? ragService.searchKnowledge(message, 3)
            : List.of();
        List<String> longTermMemoryLines = loadLongTermMemoryContext(userId, promptTopic);
        ChatModel chatModel = generalChatModelProvider.getIfAvailable();
        if (chatModel == null) {
            return buildStaticGeneralResponse(sessionId, intent, knowledgeDocuments, promptTopic);
        }

        try {
            String reply = chatModel.chat(List.of(
                SystemMessage.systemMessage(buildGeneralSystemPrompt(
                    knowledgeDocuments,
                    recentConversation,
                    longTermMemoryLines
                )),
                UserMessage.userMessage(buildGeneralUserPrompt(
                    message,
                    knowledgeDocuments,
                    recentConversation,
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
            response.setSuggestions(buildGeneralSuggestions(promptTopic));
            response.setTask(null);
            response.setRecommendedTaskDraft(buildRecommendedTaskDraft(promptTopic));
            return response;
        } catch (Exception exception) {
            log.warn("General chat model invocation failed: {}", exception.getMessage());
            return buildStaticGeneralResponse(sessionId, intent, knowledgeDocuments, promptTopic);
        }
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
        response.setSuggestions(buildGeneralSuggestions(promptTopic));
        response.setTask(null);
        response.setRecommendedTaskDraft(buildRecommendedTaskDraft(promptTopic));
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

    private boolean isReminderIntent(String message) {
        return message.contains("提醒") || message.contains("闹钟");
    }

    private boolean isTrendIntent(String message) {
        if (isAdviceOrKnowledgeIntent(message)) {
            return false;
        }
        if (isTodayDetailTrendIntent(message) && detectTrendMetric(message) != null) {
            return true;
        }
        return detectTrendMetric(message) != null
            && (message.contains("最近")
            || message.contains("趋势")
            || message.contains("怎么样")
            || message.contains("正常")
            || message.contains("偏高")
            || message.contains("偏低")
            || message.contains("够吗")
            || message.contains("情况")
            || message.contains("本周")
            || message.contains("这周")
            || message.contains("最近7天")
            || message.contains("最近30天"));
    }

    private boolean isTodayDetailTrendIntent(String message) {
        return (message.contains("今天一天") || message.contains("今天")) &&
            (message.contains("趋势") || message.contains("波动") || message.contains("变化"));
    }

    private boolean isAdviceOrKnowledgeIntent(String message) {
        return message.contains("建议")
            || message.contains("改善")
            || message.contains("怎么办")
            || message.contains("怎么做")
            || message.contains("为什么")
            || message.contains("注意什么")
            || message.contains("正常吗")
            || message.contains("要紧吗")
            || message.contains("影响")
            || message.contains("说明什么")
            || message.contains("定义")
            || message.contains("规则")
            || message.contains("支持吗")
            || message.contains("第一版")
            || message.contains("预留字段")
            || message.contains("边界");
    }

    private String detectTrendMetric(String message) {
        String normalized = message.toLowerCase(Locale.ROOT);
        if (normalized.contains("睡眠") || normalized.contains("深睡")) {
            return "sleep";
        }
        if (normalized.contains("静息心率") || normalized.contains("心率")) {
            return "heart_rate";
        }
        if (normalized.contains("血氧") || normalized.contains("spo2")) {
            return "spo2";
        }
        if (normalized.contains("步数") || normalized.contains("活动量") || normalized.contains("活动时长")
            || normalized.contains("运动")) {
            return "activity";
        }
        return null;
    }

    private int detectAnalysisDays(String message) {
        Matcher matcher = EXPLICIT_DAYS_PATTERN.matcher(message);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }
        if (message.contains("最近一个月") || message.contains("本月")) {
            return 30;
        }
        return DEFAULT_ANALYSIS_DAYS;
    }

    private String resolveTrendTool(String metric) {
        return switch (metric) {
            case "sleep" -> "analyzeSleepTrend";
            case "heart_rate" -> "analyzeHeartRateTrend";
            case "activity" -> "analyzeActivityTrend";
            case "spo2" -> "analyzeSpo2Trend";
            default -> "analyzeTrend";
        };
    }

    private List<String> buildTrendSuggestions(String metric) {
        return switch (metric) {
            case "sleep" -> List.of("给我一些改善睡眠的建议", "提醒我每天晚上11点睡觉");
            case "heart_rate" -> List.of("我最近血氧正常吗", "提醒我每天早上8点记录心率");
            case "activity" -> List.of("我这周活动量够吗", "提醒我每天晚上7点运动");
            case "spo2" -> List.of("我最近心率是不是偏高", "提醒我每天早上9点测血氧");
            default -> List.of("我最近睡眠怎么样", "提醒我每天晚上11点睡觉");
        };
    }

    private List<String> buildGeneralSuggestions(String topic) {
        return switch (topic == null ? "" : topic) {
            case "sleep" -> List.of("我最近睡眠怎么样", "提醒我每天晚上11点睡觉", "我更关注睡眠");
            case "activity" -> List.of("我这周活动量够吗", "提醒我每天晚上7点运动", "我更关注活动量");
            case "heart_rate" -> List.of("我最近心率是不是偏高", "提醒我每天早上8点记录心率", "我更关注心率");
            case "spo2" -> List.of("我最近血氧正常吗", "提醒我每天早上9点测血氧", "我更关注血氧");
            default -> List.of("我最近睡眠怎么样", "给我一些改善睡眠的建议", "提醒我每天晚上11点睡觉");
        };
    }

    private ReminderTaskDraftVO buildRecommendedTaskDraft(String topic) {
        if (!StringUtils.hasText(topic)) {
            return null;
        }
        ReminderTaskDraftVO draft = new ReminderTaskDraftVO();
        draft.setSource("AGENT");
        draft.setPriority(1);

        switch (topic) {
            case "sleep" -> {
                draft.setTaskType("SLEEP");
                draft.setContent("晚上11点准备休息");
                draft.setTriggerTime("23:00");
                draft.setRepeatRule("DAILY");
                return draft;
            }
            case "activity" -> {
                draft.setTaskType("EXERCISE");
                draft.setContent("晚上7点安排运动或散步");
                draft.setTriggerTime("19:00");
                draft.setRepeatRule("DAILY");
                return draft;
            }
            case "heart_rate" -> {
                draft.setTaskType("REPORT");
                draft.setContent("早上8点记录一次心率");
                draft.setTriggerTime("08:00");
                draft.setRepeatRule("DAILY");
                return draft;
            }
            case "spo2" -> {
                draft.setTaskType("REPORT");
                draft.setContent("早上9点关注一次血氧记录");
                draft.setTriggerTime("09:00");
                draft.setRepeatRule("DAILY");
                return draft;
            }
            default -> {
                return null;
            }
        }
    }

    private String detectReminderTaskType(String message) {
        if (message.contains("睡") || message.contains("作息")) {
            return "SLEEP";
        }
        if (message.contains("运动") || message.contains("活动")) {
            return "EXERCISE";
        }
        if (message.contains("药")) {
            return "MEDICATION";
        }
        if (message.contains("总结") || message.contains("周报") || message.contains("健康报告") || message.contains("报告")) {
            return "REPORT";
        }
        return null;
    }

    private String detectRepeatRule(String message) {
        if (message.contains("每周") || message.contains("每星期")) {
            return "WEEKLY";
        }
        if (message.contains("每天")) {
            return "DAILY";
        }
        return "ONCE";
    }

    private TimeParseResult detectTriggerTime(String message, String repeatRule) {
        Matcher clockMatcher = CLOCK_PATTERN.matcher(message);
        if (clockMatcher.find()) {
            return new TimeParseResult(clockMatcher.group(1) + ":" + clockMatcher.group(2), false);
        }

        Matcher hourMatcher = HOUR_PATTERN.matcher(message);
        if (hourMatcher.find()) {
            String period = hourMatcher.group(1);
            int hour = Integer.parseInt(hourMatcher.group(2));
            String halfOrMinute = hourMatcher.group(3);
            int minute = 0;
            if ("半".equals(halfOrMinute)) {
                minute = 30;
            } else if (hourMatcher.group(4) != null) {
                minute = Integer.parseInt(hourMatcher.group(4));
            }
            if (period != null) {
                if ((period.contains("下午") || period.contains("晚上") || period.contains("夜")) && hour < 12) {
                    hour += 12;
                }
                if (period.contains("中午") && hour < 11) {
                    hour += 12;
                }
            }
            return new TimeParseResult(String.format(Locale.ROOT, "%02d:%02d", hour, minute), false);
        }

        if ("DAILY".equals(repeatRule) || "WEEKLY".equals(repeatRule)) {
            return new TimeParseResult(DEFAULT_REMINDER_TIME, true);
        }
        return new TimeParseResult(null, false);
    }

    private String buildReminderContent(String taskType, String message) {
        return switch (taskType) {
            case "SLEEP" -> "睡眠提醒";
            case "EXERCISE" -> "运动提醒";
            case "MEDICATION" -> "服药提醒";
            case "REPORT" -> "健康总结提醒";
            default -> message;
        };
    }

    private String buildReminderReply(ReminderTaskVO task, boolean defaultedTime) {
        StringBuilder reply = new StringBuilder();
        reply.append("已为你创建提醒：")
            .append(task.getRepeatRule())
            .append(" ")
            .append(task.getTriggerTime())
            .append("，内容为“")
            .append(task.getContent())
            .append("”。");
        if (defaultedTime) {
            reply.append("你没有指定具体时间，我先默认设置为09:00。");
        }
        return reply.toString();
    }

    private String detectFollowUpTopic(String message, List<ShortTermConversationTurn> recentConversation) {
        if (!isFollowUpQuestion(message) || recentConversation == null || recentConversation.isEmpty()) {
            return null;
        }
        for (int i = recentConversation.size() - 1; i >= 0; i--) {
            ShortTermConversationTurn turn = recentConversation.get(i);
            if (StringUtils.hasText(turn.getTopic())) {
                return turn.getTopic();
            }
            if (!StringUtils.hasText(turn.getContent())) {
                continue;
            }
            String topic = detectConversationTopic(turn.getContent());
            if (StringUtils.hasText(topic)) {
                return topic;
            }
        }
        return null;
    }

    private boolean isFollowUpQuestion(String message) {
        return message.startsWith("那")
            || message.startsWith("那我")
            || message.startsWith("那如果")
            || message.startsWith("那这种情况")
            || message.startsWith("这个")
            || message.startsWith("这种情况")
            || message.startsWith("这样")
            || message.contains("继续")
            || message.contains("接下来")
            || message.contains("那要")
            || message.contains("那该");
    }

    private String detectConversationTopic(String content) {
        String metricTopic = detectTrendMetric(content);
        if (metricTopic != null) {
            return metricTopic;
        }
        if (content.contains("疲劳") || content.contains("累") || content.contains("乏力") || content.contains("精力")) {
            return "fatigue";
        }
        if (content.contains("作息")) {
            return "sleep";
        }
        return null;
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

    private String resolveResponseTopic(String userMessage, AgentChatResponseVO response, String followUpTopic) {
        if (StringUtils.hasText(followUpTopic)) {
            return followUpTopic;
        }

        if ("trend_analysis".equals(response.getIntent()) && !response.getUsedTools().isEmpty()) {
            return switch (response.getUsedTools().get(0)) {
                case "analyzeSleepTrend" -> "sleep";
                case "analyzeHeartRateTrend" -> "heart_rate";
                case "analyzeDailyHeartRateDetailTrend" -> "heart_rate";
                case "analyzeActivityTrend" -> "activity";
                case "analyzeSpo2Trend" -> "spo2";
                case "analyzeDailySpo2DetailTrend" -> "spo2";
                default -> detectConversationTopic(userMessage);
            };
        }

        if ("reminder_create".equals(response.getIntent())) {
            return detectReminderTopic(userMessage);
        }

        return detectConversationTopic(userMessage);
    }

    private String detectReminderTopic(String message) {
        String taskType = detectReminderTaskType(message);
        if (!StringUtils.hasText(taskType)) {
            return null;
        }
        return switch (taskType) {
            case "SLEEP" -> "sleep";
            case "EXERCISE" -> "activity";
            case "MEDICATION" -> "medication";
            case "REPORT" -> "report";
            default -> null;
        };
    }

    private String buildGeneralSystemPrompt(
        List<KnowledgeDocument> knowledgeDocuments,
        List<ShortTermConversationTurn> recentConversation,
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
            """ + buildLongTermMemoryContext(longTermMemoryLines)
            + buildKnowledgeContext(knowledgeDocuments)
            + buildConversationContext(recentConversation);
    }

    private String buildGeneralUserPrompt(
        String message,
        List<KnowledgeDocument> knowledgeDocuments,
        List<ShortTermConversationTurn> recentConversation,
        List<String> longTermMemoryLines
    ) {
        if (knowledgeDocuments.isEmpty()) {
            if (recentConversation == null || recentConversation.isEmpty()) {
                if (longTermMemoryLines == null || longTermMemoryLines.isEmpty()) {
                    return message;
                }
                return "用户当前问题：\n" + message + "\n\n请结合上面的长期记忆信息回答。";
            }
            return "用户当前问题：\n" + message + "\n\n请结合上面的长期记忆信息和最近对话上下文回答。";
        }
        if (recentConversation == null || recentConversation.isEmpty()) {
            if (longTermMemoryLines == null || longTermMemoryLines.isEmpty()) {
                return "用户问题：\n" + message + "\n\n请优先参考上面的知识上下文回答。";
            }
            return "用户问题：\n" + message + "\n\n请优先参考上面的知识上下文，并结合长期记忆信息回答。";
        }
        return "用户问题：\n" + message + "\n\n请优先参考上面的知识上下文，并结合长期记忆信息和最近对话上下文回答。";
    }

    private String buildLongTermMemoryContext(List<String> longTermMemoryLines) {
        if (longTermMemoryLines == null || longTermMemoryLines.isEmpty()) {
            return "\n长期记忆：无。";
        }
        StringBuilder context = new StringBuilder("\n长期记忆：");
        for (String line : longTermMemoryLines) {
            context.append("\n- ").append(line);
        }
        return context.toString();
    }

    private String buildKnowledgeContext(List<KnowledgeDocument> knowledgeDocuments) {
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

    private String buildConversationContext(List<ShortTermConversationTurn> recentConversation) {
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

    private List<String> loadLongTermMemoryContext(Long userId, String promptTopic) {
        if (userId == null) {
            return List.of();
        }
        List<com.example.healthagent.entity.LongTermMemory> memories = longTermMemoryService.listMemories(userId);
        if (memories == null || memories.isEmpty()) {
            return List.of();
        }

        Map<String, String> selected = new LinkedHashMap<>();
        for (com.example.healthagent.entity.LongTermMemory memory : memories) {
            if (memory == null || !StringUtils.hasText(memory.getMemoryKey()) || !StringUtils.hasText(memory.getMemoryValue())) {
                continue;
            }
            String key = memory.getMemoryKey();
            if ("primary_goal".equals(key)
                || "preferred_summary_style".equals(key)
                || "focus_metric".equals(key)
                || (StringUtils.hasText(promptTopic) && ("last_conclusion_" + promptTopic).equals(key))) {
                selected.putIfAbsent(key, memory.getMemoryValue());
            }
        }

        List<String> context = new ArrayList<>();
        if (selected.containsKey("primary_goal")) {
            context.add("用户长期健康目标：" + selected.get("primary_goal"));
        }
        if (selected.containsKey("preferred_summary_style")) {
            context.add("用户偏好的总结风格：" + selected.get("preferred_summary_style"));
        }
        if (selected.containsKey("focus_metric")) {
            context.add("用户长期关注的指标：" + selected.get("focus_metric"));
        }
        if (StringUtils.hasText(promptTopic) && selected.containsKey("last_conclusion_" + promptTopic)) {
            context.add("该主题最近一次重要结论：" + selected.get("last_conclusion_" + promptTopic));
        }
        return context;
    }

    private void persistConversationMemory(
        String sessionId,
        String userMessage,
        AgentChatResponseVO response,
        String topic
    ) {
        ShortTermConversationTurn userTurn = new ShortTermConversationTurn();
        userTurn.setRole("user");
        userTurn.setIntent("user_input");
        userTurn.setTopic(topic);
        userTurn.setContent(userMessage);
        userTurn.setTimestamp(LocalDateTime.now());

        ShortTermConversationTurn assistantTurn = new ShortTermConversationTurn();
        assistantTurn.setRole("assistant");
        assistantTurn.setIntent(response.getIntent());
        assistantTurn.setTopic(topic);
        assistantTurn.setContent(response.getReply());
        assistantTurn.setTimestamp(LocalDateTime.now());

        shortTermMemoryService.appendConversationTurns(sessionId, List.of(userTurn, assistantTurn));
    }

    private void persistLongTermMemory(Long userId, String userMessage, AgentChatResponseVO response, String topic) {
        if (userId == null || response == null) {
            return;
        }
        if (StringUtils.hasText(topic) && "trend_analysis".equals(response.getIntent()) && StringUtils.hasText(response.getReply())) {
            longTermMemoryService.upsertMemory(
                userId,
                "conclusion",
                "last_conclusion_" + topic,
                response.getReply(),
                "agent"
            );
        }

        String focusMetric = detectFocusMetricPreference(userMessage);
        if (StringUtils.hasText(focusMetric)) {
            longTermMemoryService.upsertMemory(
                userId,
                "preference",
                "focus_metric",
                focusMetric,
                "user"
            );
        }
    }

    private void syncProfileGoalToLongTermMemory(Long userId) {
        if (userId == null || StringUtils.hasText(longTermMemoryService.getMemoryValue(userId, "primary_goal"))) {
            return;
        }
        ProfileVO profile = profileService.getProfile(userId);
        if (profile == null || !StringUtils.hasText(profile.getHealthGoal())) {
            return;
        }
        longTermMemoryService.upsertMemory(
            userId,
            "goal",
            "primary_goal",
            profile.getHealthGoal(),
            "profile"
        );
    }

    private String detectFocusMetricPreference(String message) {
        if (!StringUtils.hasText(message)) {
            return null;
        }
        if (!(message.contains("更关注") || message.contains("主要关注") || message.contains("重点关注"))) {
            return null;
        }
        String metric = detectTrendMetric(message);
        if (metric == null) {
            return null;
        }
        return switch (metric) {
            case "sleep" -> "sleep";
            case "heart_rate" -> "heart_rate";
            case "activity" -> "activity";
            case "spo2" -> "spo2";
            default -> null;
        };
    }

    private String resolvePromptTopic(String message, String followUpTopic) {
        if (StringUtils.hasText(followUpTopic)) {
            return followUpTopic;
        }
        String metric = detectTrendMetric(message);
        if (StringUtils.hasText(metric)) {
            return metric;
        }
        if (message.contains("疲劳") || message.contains("累")) {
            return "fatigue";
        }
        if (message.contains("睡")) {
            return "sleep";
        }
        return null;
    }

    private String resolveSessionId(String sessionId) {
        if (StringUtils.hasText(sessionId)) {
            return sessionId;
        }
        return UUID.randomUUID().toString();
    }

    private record TimeParseResult(String triggerTime, boolean defaulted) {
    }
}
