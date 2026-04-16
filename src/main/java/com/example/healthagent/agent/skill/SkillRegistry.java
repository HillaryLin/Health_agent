package com.example.healthagent.agent.skill;

import com.example.healthagent.agent.AgentIntentContext;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class SkillRegistry {

    private final List<AgentSkill> skills;

    public SkillRegistry(List<AgentSkill> skills) {
        this.skills = skills == null ? List.of() : List.copyOf(skills);
    }

    public List<AgentSkill> listSkills() {
        return skills;
    }

    public Optional<AgentSkill> getSkill(String name) {
        if (!StringUtils.hasText(name)) {
            return Optional.empty();
        }
        return skills.stream()
            .filter(skill -> name.equals(skill.name()))
            .findFirst();
    }

    public Optional<AgentSkill> findSupportingSkill(String intent, String topic) {
        AgentIntentContext context = AgentIntentContext.builder()
            .intent(intent)
            .topic(topic)
            .followUp("follow_up".equals(intent))
            .build();
        return skills.stream()
            .filter(skill -> skill.supports(context))
            .findFirst();
    }
}
