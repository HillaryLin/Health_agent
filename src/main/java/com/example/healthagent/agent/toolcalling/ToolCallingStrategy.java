package com.example.healthagent.agent.toolcalling;

import com.example.healthagent.vo.agent.AgentChatResponseVO;
import java.util.Optional;

public interface ToolCallingStrategy {

    String mode();

    Optional<AgentChatResponseVO> handle(ToolCallingRequest request);
}
