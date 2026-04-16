package com.example.healthagent.agent.tool.registry;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentToolResult {

    private String toolName;
    private boolean success;
    private Object result;
    private String errorMessage;

    public static AgentToolResult success(String toolName, Object result) {
        return AgentToolResult.builder()
            .toolName(toolName)
            .success(true)
            .result(result)
            .build();
    }

    public static AgentToolResult failure(String toolName, String errorMessage) {
        return AgentToolResult.builder()
            .toolName(toolName)
            .success(false)
            .errorMessage(errorMessage)
            .build();
    }
}
