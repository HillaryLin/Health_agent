package com.example.healthagent.agent;

import com.example.healthagent.memory.ShortTermConversationTurn;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class IntentClassifier {

    private static final Pattern EXPLICIT_DAYS_PATTERN = Pattern.compile("最近\\s*(\\d{1,2})\\s*天");
    private static final int DEFAULT_ANALYSIS_DAYS = 7;

    public AgentIntentContext classify(String message, List<ShortTermConversationTurn> recentConversation) {
        String followUpTopic = detectFollowUpTopic(message, recentConversation);
        String topic = resolvePromptTopic(message, followUpTopic);
        String metric = detectTrendMetric(message);
        boolean reminder = isReminderIntent(message);
        boolean intradayTrend = isTodayDetailTrendIntent(message) && metric != null;
        boolean trend = isTrendIntent(message);
        boolean followUp = StringUtils.hasText(followUpTopic);
        String intent;
        if (reminder) {
            intent = "reminder_create";
        } else if (trend) {
            intent = "trend_analysis";
        } else if (followUp) {
            intent = "follow_up";
        } else if (isAdviceOrKnowledgeIntent(message)) {
            intent = "health_qa";
        } else {
            intent = "general";
        }

        return AgentIntentContext.builder()
            .intent(intent)
            .topic(topic)
            .metric(metric)
            .days(detectAnalysisDays(message))
            .intradayTrend(intradayTrend)
            .followUp(followUp)
            .build();
    }

    public boolean isReminderIntent(String message) {
        return message.contains("提醒") || message.contains("闹钟");
    }

    public boolean isTrendIntent(String message) {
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

    public boolean isTodayDetailTrendIntent(String message) {
        return (message.contains("今天一天") || message.contains("今天"))
            && (message.contains("趋势") || message.contains("波动") || message.contains("变化"));
    }

    public boolean isAdviceOrKnowledgeIntent(String message) {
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

    public String detectTrendMetric(String message) {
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

    public int detectAnalysisDays(String message) {
        Matcher matcher = EXPLICIT_DAYS_PATTERN.matcher(message);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }
        if (message.contains("最近一个月") || message.contains("本月")) {
            return 30;
        }
        return DEFAULT_ANALYSIS_DAYS;
    }

    public String detectFollowUpTopic(String message, List<ShortTermConversationTurn> recentConversation) {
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

    public boolean isFollowUpQuestion(String message) {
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

    public String detectConversationTopic(String content) {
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

    public String resolvePromptTopic(String message, String followUpTopic) {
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
}
