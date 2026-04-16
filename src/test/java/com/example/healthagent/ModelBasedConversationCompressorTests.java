package com.example.healthagent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.example.healthagent.memory.ConversationCompressor;
import com.example.healthagent.memory.ModelBasedConversationCompressor;
import com.example.healthagent.memory.SessionMemorySummary;
import com.example.healthagent.memory.ShortTermConversationTurn;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.response.ChatResponse;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;

@ExtendWith(MockitoExtension.class)
class ModelBasedConversationCompressorTests {

    @Mock
    private ObjectProvider<ChatModel> generalChatModelProvider;

    private ModelBasedConversationCompressor modelBasedConversationCompressor;

    @BeforeEach
    void setUp() {
        modelBasedConversationCompressor = new ModelBasedConversationCompressor(
            generalChatModelProvider,
            new ObjectMapper(),
            new ConversationCompressor()
        );
    }

    @Test
    void shouldUseModelReplyToBuildStructuredSummary() {
        when(generalChatModelProvider.getIfAvailable()).thenReturn(new ChatModel() {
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

                String reply = systemText.contains("输出必须是 JSON")
                    && userText.contains("新增需压缩的对话")
                    && userText.contains("睡眠")
                    ? """
                    {
                      "summary":"最近讨论主题：sleep\\n已形成的关键结论：\\n- 最近7天睡眠下降",
                      "keyTopics":["sleep"],
                      "keyConclusions":["最近7天睡眠下降"],
                      "recommendedActions":["固定入睡时间"],
                      "topicSummaries":{"sleep":"主题 sleep 的历史摘要：最近7天睡眠下降，建议固定入睡时间"}
                    }
                    """
                    : "{}";
                return ChatResponse.builder()
                    .aiMessage(AiMessage.from(reply))
                    .build();
            }
        });

        SessionMemorySummary summary = modelBasedConversationCompressor.compress(
            null,
            List.of(turn("assistant", "trend_analysis", "sleep", "最近7天睡眠下降"))
        );

        assertThat(summary).isNotNull();
        assertThat(summary.getSummary()).contains("最近讨论主题：sleep");
        assertThat(summary.getKeyTopics()).contains("sleep");
        assertThat(summary.getRecommendedActions()).contains("固定入睡时间");
        assertThat(summary.getTopicSummaries()).containsKey("sleep");
    }

    @Test
    void shouldFallbackToRuleCompressorWhenModelUnavailable() {
        when(generalChatModelProvider.getIfAvailable()).thenReturn(null);

        SessionMemorySummary summary = modelBasedConversationCompressor.compress(
            null,
            List.of(turn("assistant", "health_qa", "sleep", "建议你固定入睡时间"))
        );

        assertThat(summary).isNotNull();
        assertThat(summary.getSummary()).contains("最近讨论主题");
        assertThat(summary.getRecommendedActions()).isNotEmpty();
    }

    private ShortTermConversationTurn turn(String role, String intent, String topic, String content) {
        ShortTermConversationTurn turn = new ShortTermConversationTurn();
        turn.setRole(role);
        turn.setIntent(intent);
        turn.setTopic(topic);
        turn.setContent(content);
        return turn;
    }
}
