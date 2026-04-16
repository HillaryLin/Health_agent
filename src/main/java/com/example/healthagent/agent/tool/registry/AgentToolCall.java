package com.example.healthagent.agent.tool.registry;

import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentToolCall {

    private String name;
    private Map<String, Object> arguments;
}
