package com.example.healthagent;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.healthagent.agent.IntentClassifier;
import com.example.healthagent.agent.HealthQaHandler;
import com.example.healthagent.agent.MemoryContextBuilder;
import com.example.healthagent.agent.ReminderHandler;
import com.example.healthagent.agent.TaskDraftFactory;
import com.example.healthagent.agent.TrendQueryHandler;
import com.example.healthagent.agent.skill.PersonalHealthCoachSkill;
import com.example.healthagent.agent.skill.PersonalHealthCoachSkillImpl;
import com.example.healthagent.agent.tool.MemoryTool;
import com.example.healthagent.agent.tool.MemoryToolImpl;
import com.example.healthagent.agent.tool.RagTool;
import com.example.healthagent.agent.tool.RagToolImpl;
import com.example.healthagent.agent.tool.ReminderTaskTool;
import com.example.healthagent.agent.tool.ReminderTaskToolImpl;
import com.example.healthagent.agent.tool.TrendAnalysisTool;
import com.example.healthagent.agent.tool.TrendAnalysisToolImpl;
import com.example.healthagent.agent.toolcalling.ModelToolCallingHandler;
import com.example.healthagent.dto.agent.AgentChatRequest;
import com.example.healthagent.memory.ConversationCompressor;
import com.example.healthagent.memory.ShortTermConversationTurn;
import com.example.healthagent.memory.SessionMemorySummary;
import com.example.healthagent.service.AgentChatService;
import com.example.healthagent.service.LongTermMemoryService;
import com.example.healthagent.service.ProfileService;
import com.example.healthagent.service.RagService;
import com.example.healthagent.service.ReminderTaskService;
import com.example.healthagent.service.ShortTermMemoryService;
import com.example.healthagent.service.TrendAnalysisService;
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
import org.mockito.Mockito;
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

    @Test
    void shouldGenerateConversationSummaryWhenRecentWindowOverflows() {
        InMemoryShortTermMemoryService memoryService = new InMemoryShortTermMemoryService();
        String sessionId = "summary-session";
        for (int i = 0; i < 10; i++) {
            ShortTermConversationTurn turn = new ShortTermConversationTurn();
            turn.setRole(i % 2 == 0 ? "user" : "assistant");
            turn.setIntent(i < 6 ? "trend_analysis" : "health_qa");
            turn.setTopic(i < 6 ? "sleep" : "fatigue");
            turn.setContent("turn-" + i + "-建议");
            memoryService.appendConversationTurn(sessionId, turn);
        }

        List<ShortTermConversationTurn> recentConversation = memoryService.getRecentConversation(sessionId);
        SessionMemorySummary summary = memoryService.getConversationSummary(sessionId);

        assertThat(recentConversation).hasSize(8);
        assertThat(recentConversation.get(0).getContent()).isEqualTo("turn-2-建议");
        assertThat(summary).isNotNull();
        assertThat(summary.getSummary()).contains("最近讨论主题");
        assertThat(summary.getSummary()).contains("sleep");
        assertThat(summary.getRecommendedActions()).isNotEmpty();
        assertThat(summary.getTopicSummaries()).containsKey("sleep");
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
                        && userText.contains("继续上一轮关于疲劳改善的对话")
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

        @Bean
        @Primary
        LongTermMemoryService longTermMemoryService() {
            return Mockito.mock(LongTermMemoryService.class);
        }

        @Bean
        @Primary
        ProfileService profileService() {
            return Mockito.mock(ProfileService.class);
        }

        @Bean
        @Primary
        TrendAnalysisService trendAnalysisService() {
            return Mockito.mock(TrendAnalysisService.class);
        }

        @Bean
        IntentClassifier intentClassifier() {
            return new IntentClassifier();
        }

        @Bean
        TaskDraftFactory taskDraftFactory() {
            return new TaskDraftFactory();
        }

        @Bean
        TrendAnalysisTool trendAnalysisTool(TrendAnalysisService trendAnalysisService) {
            return new TrendAnalysisToolImpl(trendAnalysisService);
        }

        @Bean
        TrendQueryHandler trendQueryHandler(TrendAnalysisTool trendAnalysisTool, TaskDraftFactory taskDraftFactory) {
            return new TrendQueryHandler(trendAnalysisTool, taskDraftFactory);
        }

        @Bean
        ReminderHandler reminderHandler(ReminderTaskService reminderTaskService) {
            return new ReminderHandler(new ReminderTaskToolImpl(reminderTaskService));
        }

        @Bean
        MemoryTool memoryTool(ShortTermMemoryService shortTermMemoryService, LongTermMemoryService longTermMemoryService) {
            return new MemoryToolImpl(shortTermMemoryService, longTermMemoryService);
        }

        @Bean
        RagTool ragTool(RagService ragService) {
            return new RagToolImpl(ragService);
        }

        @Bean
        PersonalHealthCoachSkill personalHealthCoachSkill(
            TrendAnalysisTool trendAnalysisTool,
            RagTool ragTool,
            MemoryTool memoryTool,
            TaskDraftFactory taskDraftFactory,
            @org.springframework.beans.factory.annotation.Qualifier("generalChatModel") org.springframework.beans.factory.ObjectProvider<ChatModel> generalChatModelProvider
        ) {
            return new PersonalHealthCoachSkillImpl(
                trendAnalysisTool,
                ragTool,
                memoryTool,
                new MemoryContextBuilder(memoryTool),
                taskDraftFactory,
                generalChatModelProvider
            );
        }

        @Bean
        HealthQaHandler healthQaHandler(
            RagTool ragTool,
            MemoryTool memoryTool,
            IntentClassifier intentClassifier,
            TaskDraftFactory taskDraftFactory,
            PersonalHealthCoachSkill personalHealthCoachSkill,
            ModelToolCallingHandler modelToolCallingHandler,
            @org.springframework.beans.factory.annotation.Qualifier("generalChatModel") org.springframework.beans.factory.ObjectProvider<ChatModel> generalChatModelProvider
        ) {
            return new HealthQaHandler(
                ragTool,
                new MemoryContextBuilder(memoryTool),
                intentClassifier,
                taskDraftFactory,
                personalHealthCoachSkill,
                modelToolCallingHandler,
                generalChatModelProvider
            );
        }

        @Bean
        @Primary
        ModelToolCallingHandler modelToolCallingHandler() {
            return Mockito.mock(ModelToolCallingHandler.class);
        }

        @Bean
        @Primary
        ReminderTaskService reminderTaskService() {
            return Mockito.mock(ReminderTaskService.class);
        }

        @Bean
        @Primary
        RagService ragService() {
            return Mockito.mock(RagService.class);
        }
    }

    static class InMemoryShortTermMemoryService implements ShortTermMemoryService {

        private static final int MAX_TURNS = 8;
        private final ConversationCompressor conversationCompressor = new ConversationCompressor();
        private final Map<String, List<ShortTermConversationTurn>> sessionTurns = new HashMap<>();
        private final Map<String, SessionMemorySummary> sessionSummaries = new HashMap<>();

        @Override
        public List<ShortTermConversationTurn> getRecentConversation(String sessionId) {
            return new ArrayList<>(sessionTurns.getOrDefault(sessionId, Collections.emptyList()));
        }

        @Override
        public SessionMemorySummary getConversationSummary(String sessionId) {
            return sessionSummaries.get(sessionId);
        }

        @Override
        public String getTopicSummary(String sessionId, String topic) {
            SessionMemorySummary summary = sessionSummaries.get(sessionId);
            if (summary == null || summary.getTopicSummaries() == null) {
                return null;
            }
            return summary.getTopicSummaries().get(topic);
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
            int overflowSize = Math.max(0, currentTurns.size() - MAX_TURNS);
            if (overflowSize > 0) {
                SessionMemorySummary updatedSummary = conversationCompressor.compress(
                    sessionSummaries.get(sessionId),
                    new ArrayList<>(currentTurns.subList(0, overflowSize))
                );
                sessionSummaries.put(sessionId, updatedSummary);
            }
            sessionTurns.put(sessionId, new ArrayList<>(currentTurns.subList(overflowSize, currentTurns.size())));
        }
    }
}
