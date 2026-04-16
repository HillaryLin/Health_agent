package com.example.healthagent.agent;

import com.example.healthagent.agent.tool.ReminderTaskTool;
import com.example.healthagent.dto.task.ReminderTaskCreateRequest;
import com.example.healthagent.vo.agent.AgentChatResponseVO;
import com.example.healthagent.vo.task.ReminderTaskVO;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@RequiredArgsConstructor
public class ReminderHandler {

    private static final Pattern CLOCK_PATTERN = Pattern.compile("(?<!\\d)(\\d{1,2}):(\\d{2})(?!\\d)");
    private static final Pattern HOUR_PATTERN = Pattern.compile("(早上|上午|中午|下午|晚上|夜里|夜间)?\\s*(\\d{1,2})\\s*点\\s*(半|([0-5]?\\d)分?)?");
    private static final String DEFAULT_REMINDER_TIME = "09:00";

    private final ReminderTaskTool reminderTaskTool;

    public AgentChatResponseVO handle(Long userId, String sessionId, String message) {
        String taskType = detectReminderTaskType(message);
        if (taskType == null) {
            return buildFallbackResponse(
                sessionId,
                "我可以先帮你创建睡眠、运动、服药或健康总结提醒。你可以把提醒目标说得更明确一点。"
            );
        }

        String repeatRule = detectRepeatRule(message);
        TimeParseResult timeParseResult = detectTriggerTime(message, repeatRule);
        if (!StringUtils.hasText(timeParseResult.triggerTime())) {
            return buildFallbackResponse(
                sessionId,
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

        ReminderTaskVO task = reminderTaskTool.createReminder(createRequest);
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

    public String detectReminderTopic(String message) {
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

    private AgentChatResponseVO buildFallbackResponse(String sessionId, String reply) {
        AgentChatResponseVO response = new AgentChatResponseVO();
        response.setSessionId(sessionId);
        response.setIntent("reminder_create");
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

    private record TimeParseResult(String triggerTime, boolean defaulted) {
    }
}
