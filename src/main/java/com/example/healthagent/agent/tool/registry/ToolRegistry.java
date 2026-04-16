package com.example.healthagent.agent.tool.registry;

import java.util.List;
import java.util.Optional;

public interface ToolRegistry {

    List<AgentToolDefinition> listTools();

    Optional<AgentToolDefinition> getTool(String name);

    AgentToolResult execute(AgentToolCall toolCall);
}
