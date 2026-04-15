package com.example.healthagent.service;

import com.example.healthagent.dto.agent.AgentChatRequest;
import com.example.healthagent.vo.agent.AgentChatResponseVO;

public interface AgentChatService {

    AgentChatResponseVO chat(AgentChatRequest request);
}
