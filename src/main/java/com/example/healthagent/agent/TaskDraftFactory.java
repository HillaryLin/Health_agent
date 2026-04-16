package com.example.healthagent.agent;

import com.example.healthagent.vo.task.ReminderTaskDraftVO;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class TaskDraftFactory {

    public List<String> buildTrendSuggestions(String metric) {
        return switch (metric) {
            case "sleep" -> List.of("给我一些改善睡眠的建议", "提醒我每天晚上11点睡觉");
            case "heart_rate" -> List.of("我最近血氧正常吗", "提醒我每天早上8点记录心率");
            case "activity" -> List.of("我这周活动量够吗", "提醒我每天晚上7点运动");
            case "spo2" -> List.of("我最近心率是不是偏高", "提醒我每天早上9点测血氧");
            default -> List.of("我最近睡眠怎么样", "提醒我每天晚上11点睡觉");
        };
    }

    public List<String> buildGeneralSuggestions(String topic) {
        return switch (topic == null ? "" : topic) {
            case "sleep" -> List.of("我最近睡眠怎么样", "提醒我每天晚上11点睡觉", "我更关注睡眠");
            case "activity" -> List.of("我这周活动量够吗", "提醒我每天晚上7点运动", "我更关注活动量");
            case "heart_rate" -> List.of("我最近心率是不是偏高", "提醒我每天早上8点记录心率", "我更关注心率");
            case "spo2" -> List.of("我最近血氧正常吗", "提醒我每天早上9点测血氧", "我更关注血氧");
            default -> List.of("我最近睡眠怎么样", "给我一些改善睡眠的建议", "提醒我每天晚上11点睡觉");
        };
    }

    public ReminderTaskDraftVO buildRecommendedTaskDraft(String topic) {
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
}
