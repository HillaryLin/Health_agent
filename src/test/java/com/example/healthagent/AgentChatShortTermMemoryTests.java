package com.example.healthagent;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.healthagent.dto.agent.AgentChatRequest;
import com.example.healthagent.memory.ShortTermConversationTurn;
import com.example.healthagent.service.AgentChatService;
import com.example.healthagent.service.ShortTermMemoryService;
import com.example.healthagent.vo.agent.AgentChatResponseVO;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.response.ChatResponse;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@SpringBootTest(properties = {
    "health-agent.ai.enabled=false"
})
class AgentChatShortTermMemoryTests {

    @Autowired
    private AgentChatService agentChatService;

    @Autowired
    private ShortTermMemoryService shortTermMemoryService;

    @Test
    void shouldUseRecentConversationContextForFollowUpQuestion() {
        String sessionId = "test-memory-session-" + System.nanoTime();

        AgentChatRequest firstRequest = new AgentChatRequest();
        firstRequest.setUserId(1L);
        firstRequest.setSessionId(sessionId);
        firstRequest.setMessage("我最近总觉得有点累");

        AgentChatResponseVO firstResponse = agentChatService.chat(firstRequest);
        assertThat(firstResponse.getReply()).isEqualTo("普通回答");

        AgentChatRequest secondRequest = new AgentChatRequest();
        secondRequest.setUserId(1L);
        secondRequest.setSessionId(sessionId);
        secondRequest.setMessage("那我该怎么改善？");

        AgentChatResponseVO secondResponse = agentChatService.chat(secondRequest);
        assertThat(secondResponse.getReply()).isEqualTo("已结合最近对话上下文回答");
        assertThat(secondResponse.getIntent()).isNotEqualTo("general");

        List<ShortTermConversationTurn> recentConversation = shortTermMemoryService.getRecentConversation(sessionId);
        assertThat(recentConversation).hasSize(4);
        assertThat(recentConversation.get(0).getTopic()).isEqualTo("fatigue");
        assertThat(recentConversation.get(0).getContent()).isEqualTo("我最近总觉得有点累");
        assertThat(recentConversation.get(1).getTopic()).isEqualTo("fatigue");
        assertThat(recentConversation.get(1).getContent()).isEqualTo("普通回答");
        assertThat(recentConversation.get(2).getTopic()).isEqualTo("fatigue");
        assertThat(recentConversation.get(2).getContent()).isEqualTo("那我该怎么改善？");
        assertThat(recentConversation.get(3).getTopic()).isEqualTo("fatigue");
        assertThat(recentConversation.get(3).getContent()).isEqualTo("已结合最近对话上下文回答");
    }

    @TestConfiguration
    static class TestChatModelConfig {

        @Bean("generalChatModel")
        @Primary
        ChatModel generalChatModel() {
            return new ChatModel() {
                @Override
                public ChatResponse chat(List<ChatMessage> messages) {
                    String systemText = messages.stream()
                        .filter(SystemMessage.class::isInstance)
                        .map(SystemMessage.class::cast)
                        .map(SystemMessage::text)
                        .findFirst()
                        .orElse("");
                    String userText = messages.stream()
                        .filter(UserMessage.class::isInstance)
                        .map(UserMessage.class::cast)
                        .map(UserMessage::singleText)
                        .findFirst()
                        .orElse("");

                    String reply = systemText.contains("我最近总觉得有点累")
                        && userText.contains("那我该怎么改善？")
                        && userText.contains("疲劳改善建议")
                        ? "已结合最近对话上下文回答"
                        : "普通回答";

                    return ChatResponse.builder()
                        .aiMessage(AiMessage.from(reply))
                        .build();
                }
            };
        }

        @Bean
        @Primary
        ShortTermMemoryService shortTermMemoryService() {
            return new InMemoryShortTermMemoryService();
        }
    }

    static class InMemoryShortTermMemoryService implements ShortTermMemoryService {

        private static final int MAX_TURNS = 8;
        private final Map<String, List<ShortTermConversationTurn>> sessionTurns = new HashMap<>();

        @Override
        public List<ShortTermConversationTurn> getRecentConversation(String sessionId) {
            return new ArrayList<>(sessionTurns.getOrDefault(sessionId, Collections.emptyList()));
        }

        @Override
        public void appendConversationTurn(String sessionId, ShortTermConversationTurn turn) {
            appendConversationTurns(sessionId, List.of(turn));
        }

        @Override
        public void appendConversationTurns(String sessionId, List<ShortTermConversationTurn> turns) {
            List<ShortTermConversationTurn> currentTurns =
                new ArrayList<>(sessionTurns.getOrDefault(sessionId, Collections.emptyList()));
            for (ShortTermConversationTurn turn : turns) {
                if (turn.getTimestamp() == null) {
                    turn.setTimestamp(LocalDateTime.now());
                }
                currentTurns.add(turn);
            }
            int trimStart = Math.max(0, currentTurns.size() - MAX_TURNS);
            sessionTurns.put(sessionId, new ArrayList<>(currentTurns.subList(trimStart, currentTurns.size())));
        }
    }
}
