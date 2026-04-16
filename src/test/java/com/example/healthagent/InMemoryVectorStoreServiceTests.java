package com.example.healthagent;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.healthagent.rag.DeterministicEmbeddingService;
import com.example.healthagent.rag.DocumentChunk;
import com.example.healthagent.rag.InMemoryVectorStoreService;
import com.example.healthagent.rag.VectorSearchResult;
import java.util.List;
import org.junit.jupiter.api.Test;

class InMemoryVectorStoreServiceTests {

    private final DeterministicEmbeddingService embeddingService = new DeterministicEmbeddingService();

    @Test
    void shouldSearchMostRelevantChunkFromMemoryVectorStore() {
        InMemoryVectorStoreService vectorStoreService = new InMemoryVectorStoreService(embeddingService);
        DocumentChunk sleepChunk = chunk("睡眠改善建议模板", "sleep", "睡眠不足时建议调整作息，减少睡前屏幕暴露。");
        DocumentChunk spo2Chunk = chunk("血氧关注边界", "spo2", "血氧偏低时只做关注提示，不输出疾病判断。");
        vectorStoreService.rebuild(List.of(sleepChunk, spo2Chunk));

        List<VectorSearchResult> results = vectorStoreService.search(embeddingService.embed("睡眠怎么改善"), 2);

        assertThat(results).isNotEmpty();
        assertThat(results.get(0).getChunk().getCategory()).isEqualTo("sleep");
        assertThat(results.get(0).getScore()).isGreaterThan(0.0);
    }

    private DocumentChunk chunk(String title, String category, String content) {
        return DocumentChunk.builder()
            .documentId(1L)
            .title(title)
            .category(category)
            .content(content)
            .source("test")
            .chunkIndex(0)
            .build();
    }
}
