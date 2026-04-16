package com.example.healthagent.agent.toolcalling;

import com.example.healthagent.vo.agent.AgentChatResponseVO;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class LangChain4jToolCallingStrategy implements ToolCallingStrategy {

    private static final Logger log = LoggerFactory.getLogger(LangChain4jToolCallingStrategy.class);

    @Override
    public String mode() {
        return "langchain4j";
    }

    @Override
    public Optional<AgentChatResponseVO> handle(ToolCallingRequest request) {
        log.debug("LangChain4j native tool calling strategy is reserved, falling back to JSON strategy.");
        return Optional.empty();
    }
}
