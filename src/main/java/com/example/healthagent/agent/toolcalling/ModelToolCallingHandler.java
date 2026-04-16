package com.example.healthagent.agent.toolcalling;

import com.example.healthagent.memory.ShortTermConversationTurn;
import com.example.healthagent.vo.agent.AgentChatResponseVO;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class ModelToolCallingHandler {

    private final ToolCallingStrategyRouter strategyRouter;

    public ModelToolCallingHandler(ToolCallingStrategyRouter strategyRouter) {
        this.strategyRouter = strategyRouter;
    }

    public Optional<AgentChatResponseVO> handle(
        Long userId,
        String sessionId,
        String message,
        String topic,
        List<ShortTermConversationTurn> recentConversation
    ) {
        return strategyRouter.handle(ToolCallingRequest.builder()
            .userId(userId)
            .sessionId(sessionId)
            .message(message)
            .topic(topic)
            .recentConversation(recentConversation)
            .build());
    }
}
