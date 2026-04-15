package com.example.healthagent.vo.task;

import lombok.Data;

@Data
public class ReminderTaskDraftVO {

    private String taskType;
    private String content;
    private String triggerTime;
    private String repeatRule;
    private String source;
    private Integer priority;
}
