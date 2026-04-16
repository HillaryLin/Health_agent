package com.example.healthagent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.healthagent.entity.KnowledgeDocument;
import com.example.healthagent.mapper.KnowledgeDocumentMapper;
import com.example.healthagent.rag.RagRetriever;
import com.example.healthagent.service.impl.RagServiceImpl;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RagServiceImplTests {

    @Mock
    private KnowledgeDocumentMapper knowledgeDocumentMapper;

    @Mock
    private RagRetriever ragRetriever;

    private RagServiceImpl ragService;

    @BeforeEach
    void setUp() {
        ragService = new RagServiceImpl(knowledgeDocumentMapper, ragRetriever);
    }

    @Test
    void shouldPreferVectorRetrieverWhenVectorResultsExist() {
        KnowledgeDocument document = knowledgeDocument("睡眠改善建议模板", "sleep", "睡眠不足时建议规律作息。");
        when(ragRetriever.retrieve("睡眠怎么改善", 3)).thenReturn(List.of(document));

        List<KnowledgeDocument> results = ragService.searchKnowledge("睡眠怎么改善", 3);

        assertThat(results).containsExactly(document);
        verifyNoInteractions(knowledgeDocumentMapper);
    }

    @Test
    void shouldFallbackToKeywordSearchWhenVectorRetrieverReturnsEmpty() {
        KnowledgeDocument document = knowledgeDocument("血氧关注边界", "spo2", "血氧偏低时只做关注提示。");
        when(ragRetriever.retrieve("血氧偏低注意什么", 3)).thenReturn(List.of());
        when(knowledgeDocumentMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(document));

        List<KnowledgeDocument> results = ragService.searchKnowledge("血氧偏低注意什么", 3);

        assertThat(results).containsExactly(document);
        verify(knowledgeDocumentMapper).selectList(any(LambdaQueryWrapper.class));
    }

    private KnowledgeDocument knowledgeDocument(String title, String category, String content) {
        KnowledgeDocument document = new KnowledgeDocument();
        document.setId(1L);
        document.setTitle(title);
        document.setCategory(category);
        document.setContent(content);
        document.setSource("test");
        document.setStatus("ACTIVE");
        return document;
    }
}
