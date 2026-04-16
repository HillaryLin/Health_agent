package com.example.healthagent.agent.toolcalling;

import com.example.healthagent.vo.agent.AgentChatResponseVO;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class ToolCallingStrategyRouter {

    private static final String DEFAULT_MODE = "json";

    private final List<ToolCallingStrategy> strategies;
    private final String mode;

    public ToolCallingStrategyRouter(
        List<ToolCallingStrategy> strategies,
        @Value("${health-agent.agent.tool-calling.mode:json}") String mode
    ) {
        this.strategies = strategies == null ? List.of() : List.copyOf(strategies);
        this.mode = normalizeMode(mode);
    }

    public Optional<AgentChatResponseVO> handle(ToolCallingRequest request) {
        Optional<AgentChatResponseVO> selectedResponse = findStrategy(mode)
            .flatMap(strategy -> strategy.handle(request));
        if (selectedResponse.isPresent() || DEFAULT_MODE.equals(mode)) {
            return selectedResponse;
        }
        return findStrategy(DEFAULT_MODE).flatMap(strategy -> strategy.handle(request));
    }

    private Optional<ToolCallingStrategy> findStrategy(String targetMode) {
        return strategies.stream()
            .filter(strategy -> targetMode.equals(strategy.mode()))
            .findFirst();
    }

    private String normalizeMode(String rawMode) {
        if (!StringUtils.hasText(rawMode)) {
            return DEFAULT_MODE;
        }
        return rawMode.trim().toLowerCase(Locale.ROOT);
    }
}
