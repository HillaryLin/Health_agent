package com.example.healthagent.dto.agent;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AgentChatRequest {

    @NotNull(message = "userId cannot be null")
    private Long userId;
    private String sessionId;
    @jakarta.validation.constraints.NotBlank(message = "message cannot be blank")
    private String message;
}
