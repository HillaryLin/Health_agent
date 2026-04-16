package com.example.healthagent;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.healthagent.memory.ConversationCompressor;
import com.example.healthagent.memory.SessionMemorySummary;
import com.example.healthagent.memory.ShortTermConversationTurn;
import java.util.List;
import org.junit.jupiter.api.Test;

class ConversationCompressorTests {

    private final ConversationCompressor conversationCompressor = new ConversationCompressor();

    @Test
    void shouldCompressOverflowTurnsIntoStructuredSummary() {
        ShortTermConversationTurn turn1 = turn("user", "user_input", "sleep", "我最近睡眠不太好");
        ShortTermConversationTurn turn2 = turn(
            "assistant",
            "trend_analysis",
            "sleep",
            "最近7天平均睡眠时长6.00小时，存在4天睡眠不足，整体呈下降趋势。"
        );
        ShortTermConversationTurn turn3 = turn(
            "assistant",
            "health_qa",
            "sleep",
            "建议你先把入睡时间固定下来，并减少睡前屏幕暴露。"
        );

        SessionMemorySummary summary = conversationCompressor.compress(null, List.of(turn1, turn2, turn3));

        assertThat(summary).isNotNull();
        assertThat(summary.getKeyTopics()).contains("sleep");
        assertThat(summary.getKeyConclusions()).anyMatch(item -> item.contains("睡眠不足"));
        assertThat(summary.getRecommendedActions()).anyMatch(item -> item.contains("建议"));
        assertThat(summary.getTopicSummaries()).containsKey("sleep");
        assertThat(summary.getTopicSummaries().get("sleep")).contains("我最近睡眠不太好");
        assertThat(summary.getSummary()).contains("最近讨论主题");
        assertThat(summary.getSummary()).contains("已形成的关键结论");
        assertThat(summary.getSummary()).contains("已给出的建议或任务");
    }

    @Test
    void shouldBuildSeparateTopicSummariesForDifferentTopics() {
        SessionMemorySummary summary = conversationCompressor.compress(
            null,
            List.of(
                turn("assistant", "health_qa", "sleep", "建议固定入睡时间"),
                turn("assistant", "health_qa", "spo2", "血氧偏低时先确认佩戴是否准确")
            )
        );

        assertThat(summary.getTopicSummaries()).containsKeys("sleep", "spo2");
        assertThat(summary.getTopicSummaries().get("sleep")).contains("固定入睡时间");
        assertThat(summary.getTopicSummaries().get("spo2")).contains("血氧偏低");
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
