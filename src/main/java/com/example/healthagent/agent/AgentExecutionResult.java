package com.example.healthagent.agent;

import com.example.healthagent.vo.agent.AgentChatResponseVO;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class AgentExecutionResult {

    AgentIntentContext intentContext;
    AgentChatResponseVO response;
    String responseTopic;
}
