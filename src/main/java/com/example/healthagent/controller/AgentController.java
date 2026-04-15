package com.example.healthagent.controller;

import com.example.healthagent.common.result.Result;
import com.example.healthagent.dto.agent.AgentChatRequest;
import com.example.healthagent.service.AgentChatService;
import com.example.healthagent.vo.agent.AgentChatResponseVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/agent")
@RequiredArgsConstructor
@Tag(name = "Agent 对话")
public class AgentController {

    private final AgentChatService agentChatService;

    @PostMapping("/chat")
    @Operation(summary = "Agent 对话入口")
    public Result<AgentChatResponseVO> chat(@Valid @RequestBody AgentChatRequest request) {
        return Result.success(agentChatService.chat(request));
    }
}
