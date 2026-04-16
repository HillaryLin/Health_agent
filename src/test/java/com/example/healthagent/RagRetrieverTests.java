package com.example.healthagent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.healthagent.entity.KnowledgeDocument;
import com.example.healthagent.mapper.KnowledgeDocumentMapper;
import com.example.healthagent.rag.DeterministicEmbeddingService;
import com.example.healthagent.rag.InMemoryVectorStoreService;
import com.example.healthagent.rag.RagRetriever;
import com.example.healthagent.rag.SimpleDocumentSplitter;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RagRetrieverTests {

    @Mock
    private KnowledgeDocumentMapper knowledgeDocumentMapper;

    @Test
    void shouldRetrieveKnowledgeDocumentByVectorSimilarity() {
        DeterministicEmbeddingService embeddingService = new DeterministicEmbeddingService();
        RagRetriever retriever = new RagRetriever(
            knowledgeDocumentMapper,
            new SimpleDocumentSplitter(),
            embeddingService,
            new InMemoryVectorStoreService(embeddingService)
        );
        when(knowledgeDocumentMapper.selectList(any(LambdaQueryWrapper.class)))
            .thenReturn(List.of(
                knowledgeDocument(1L, "睡眠改善建议模板", "sleep", "睡眠不足时建议规律作息，减少晚间咖啡因。"),
                knowledgeDocument(2L, "血氧关注边界", "spo2", "血氧偏低时只做关注提示，不做疾病判断。")
            ));

        List<KnowledgeDocument> results = retriever.retrieve("怎么改善睡眠", 1);

        assertThat(results).hasSize(1);
        assertThat(results.get(0).getTitle()).isEqualTo("睡眠改善建议模板");
        assertThat(results.get(0).getContent()).contains("规律作息");
    }

    private KnowledgeDocument knowledgeDocument(Long id, String title, String category, String content) {
        KnowledgeDocument document = new KnowledgeDocument();
        document.setId(id);
        document.setTitle(title);
        document.setCategory(category);
        document.setContent(content);
        document.setSource("test");
        document.setStatus("ACTIVE");
        return document;
    }
}
