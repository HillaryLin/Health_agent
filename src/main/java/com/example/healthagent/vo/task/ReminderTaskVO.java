package com.example.healthagent.vo.task;

import lombok.Data;

@Data
public class ReminderTaskVO {

    private Long taskId;
    private String taskType;
    private String content;
    private String triggerTime;
    private String repeatRule;
    private String source;
    private String status;
    private Integer priority;
}
