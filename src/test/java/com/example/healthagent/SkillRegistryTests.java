package com.example.healthagent;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.healthagent.agent.AgentIntentContext;
import com.example.healthagent.agent.skill.AgentSkill;
import com.example.healthagent.agent.skill.SkillRegistry;
import java.util.List;
import org.junit.jupiter.api.Test;

class SkillRegistryTests {

    @Test
    void shouldFindSkillByNameAndSupportedIntent() {
        AgentSkill skill = new AgentSkill() {
            @Override
            public String name() {
                return "demo_skill";
            }

            @Override
            public boolean supports(AgentIntentContext intentContext) {
                return "health_qa".equals(intentContext.getIntent());
            }
        };
        SkillRegistry registry = new SkillRegistry(List.of(skill));

        assertThat(registry.getSkill("demo_skill")).contains(skill);
        assertThat(registry.findSupportingSkill("health_qa", "sleep")).contains(skill);
        assertThat(registry.findSupportingSkill("trend_analysis", "sleep")).isEmpty();
    }
}
