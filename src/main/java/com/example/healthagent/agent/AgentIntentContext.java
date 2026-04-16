package com.example.healthagent.agent;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class AgentIntentContext {

    private String intent;
    private String topic;
    private String metric;
    private Integer days;
    private boolean intradayTrend;
    private boolean followUp;
}
