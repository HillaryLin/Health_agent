package com.example.healthagent.agent.skill;

import com.example.healthagent.memory.ShortTermConversationTurn;
import com.example.healthagent.vo.agent.AgentChatResponseVO;
import java.util.List;
import org.springframework.util.StringUtils;

public interface PersonalHealthCoachSkill extends AgentSkill {

    @Override
    default String name() {
        return "personal_health_coach";
    }

    @Override
    default boolean supports(com.example.healthagent.agent.AgentIntentContext intentContext) {
        if (intentContext == null) {
            return false;
        }
        return "health_qa".equals(intentContext.getIntent())
            || intentContext.isFollowUp()
            || StringUtils.hasText(intentContext.getTopic());
    }

    AgentChatResponseVO coach(
        Long userId,
        String sessionId,
        String message,
        List<ShortTermConversationTurn> recentConversation,
        String promptTopic,
        boolean followUp
    );
}
