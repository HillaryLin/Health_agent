package com.example.healthagent.agent.toolcalling;

import com.example.healthagent.memory.ShortTermConversationTurn;
import java.util.List;
import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class ToolCallingRequest {

    Long userId;
    String sessionId;
    String message;
    String topic;
    List<ShortTermConversationTurn> recentConversation;
}
