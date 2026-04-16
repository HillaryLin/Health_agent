package com.example.healthagent;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.healthagent.rag.DeterministicEmbeddingService;
import org.junit.jupiter.api.Test;

class DeterministicEmbeddingServiceTests {

    private final DeterministicEmbeddingService embeddingService = new DeterministicEmbeddingService();

    @Test
    void shouldReturnDeterministicNormalizedVector() {
        double[] first = embeddingService.embed("睡眠改善建议");
        double[] second = embeddingService.embed("睡眠改善建议");

        assertThat(first).hasSize(DeterministicEmbeddingService.DIMENSION);
        assertThat(first).containsExactly(second);
        assertThat(norm(first)).isBetween(0.99, 1.01);
    }

    @Test
    void shouldGiveHigherSimilarityForRelatedHealthTopic() {
        double[] query = embeddingService.embed("睡眠改善建议");
        double[] related = embeddingService.embed("睡眠不足时建议先调整作息，减少晚间咖啡因。");
        double[] unrelated = embeddingService.embed("血氧偏低时只做关注提示，不做疾病判断。");

        assertThat(cosine(query, related)).isGreaterThan(cosine(query, unrelated));
    }

    private double norm(double[] vector) {
        double sum = 0.0;
        for (double value : vector) {
            sum += value * value;
        }
        return Math.sqrt(sum);
    }

    private double cosine(double[] left, double[] right) {
        double dot = 0.0;
        for (int index = 0; index < left.length; index++) {
            dot += left[index] * right[index];
        }
        return dot;
    }
}
