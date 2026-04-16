package com.example.healthagent.agent.toolcalling;

import java.util.Map;
import lombok.Data;

@Data
public class ModelToolPlan {

    private boolean needTool;
    private String toolName;
    private Map<String, Object> arguments;
    private String reason;
}
