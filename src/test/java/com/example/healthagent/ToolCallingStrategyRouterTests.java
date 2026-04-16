package com.example.healthagent;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.healthagent.agent.toolcalling.ToolCallingRequest;
import com.example.healthagent.agent.toolcalling.ToolCallingStrategy;
import com.example.healthagent.agent.toolcalling.ToolCallingStrategyRouter;
import com.example.healthagent.vo.agent.AgentChatResponseVO;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ToolCallingStrategyRouterTests {

    @Test
    void shouldFallbackToJsonStrategyWhenConfiguredStrategyReturnsEmpty() {
        AgentChatResponseVO jsonResponse = new AgentChatResponseVO();
        jsonResponse.setReply("json fallback");
        ToolCallingStrategy langChain4jStrategy = strategy("langchain4j", Optional.empty());
        ToolCallingStrategy jsonStrategy = strategy("json", Optional.of(jsonResponse));
        ToolCallingStrategyRouter router = new ToolCallingStrategyRouter(
            List.of(langChain4jStrategy, jsonStrategy),
            "langchain4j"
        );

        Optional<AgentChatResponseVO> response = router.handle(ToolCallingRequest.builder()
            .message("结合我的数据看看睡眠")
            .build());

        assertThat(response).contains(jsonResponse);
    }

    @Test
    void shouldUseJsonStrategyByDefault() {
        AgentChatResponseVO jsonResponse = new AgentChatResponseVO();
        jsonResponse.setReply("json mode");
        ToolCallingStrategyRouter router = new ToolCallingStrategyRouter(
            List.of(strategy("json", Optional.of(jsonResponse))),
            ""
        );

        Optional<AgentChatResponseVO> response = router.handle(ToolCallingRequest.builder()
            .message("结合我的数据看看睡眠")
            .build());

        assertThat(response).contains(jsonResponse);
    }

    private ToolCallingStrategy strategy(String mode, Optional<AgentChatResponseVO> response) {
        return new ToolCallingStrategy() {
            @Override
            public String mode() {
                return mode;
            }

            @Override
            public Optional<AgentChatResponseVO> handle(ToolCallingRequest request) {
                return response;
            }
        };
    }
}
