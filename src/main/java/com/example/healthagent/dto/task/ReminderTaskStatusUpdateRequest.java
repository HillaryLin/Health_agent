package com.example.healthagent.dto.task;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ReminderTaskStatusUpdateRequest {

    @NotBlank(message = "status cannot be blank")
    private String status;
}
