package com.example.healthagent.dto.task;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class ReminderTaskCreateRequest {

    @NotNull(message = "userId cannot be null")
    private Long userId;
    @NotBlank(message = "taskType cannot be blank")
    private String taskType;
    @NotBlank(message = "content cannot be blank")
    private String content;
    @NotBlank(message = "triggerTime cannot be blank")
    private String triggerTime;
    @NotBlank(message = "repeatRule cannot be blank")
    private String repeatRule;
    private String source;
    @Min(value = 0, message = "priority cannot be negative")
    private Integer priority;
}
