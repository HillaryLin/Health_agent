package com.example.healthagent.agent.skill;

import com.example.healthagent.agent.AgentIntentContext;

public interface AgentSkill {

    String name();

    boolean supports(AgentIntentContext intentContext);
}
