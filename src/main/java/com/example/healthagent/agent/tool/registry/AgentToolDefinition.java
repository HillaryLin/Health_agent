package com.example.healthagent.agent.tool.registry;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentToolDefinition {

    private String name;
    private String description;
    private List<AgentToolParameter> parameters;
    private boolean enabled;
}
