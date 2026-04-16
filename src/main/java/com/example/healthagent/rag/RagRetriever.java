package com.example.healthagent.rag;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.healthagent.entity.KnowledgeDocument;
import com.example.healthagent.mapper.KnowledgeDocumentMapper;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@RequiredArgsConstructor
public class RagRetriever {

    private final KnowledgeDocumentMapper knowledgeDocumentMapper;
    private final DocumentSplitter documentSplitter;
    private final EmbeddingService embeddingService;
    private final VectorStoreService vectorStoreService;
    private final AtomicBoolean indexBuilt = new AtomicBoolean(false);

    public List<KnowledgeDocument> retrieve(String query, int limit) {
        if (!StringUtils.hasText(query) || limit <= 0) {
            return List.of();
        }

        ensureIndexReady();
        if (!vectorStoreService.isReady()) {
            return List.of();
        }

        double[] queryVector = embeddingService.embed(query);
        return vectorStoreService.search(queryVector, limit).stream()
            .map(result -> toKnowledgeDocument(result.getChunk()))
            .toList();
    }

    public synchronized void rebuildIndex() {
        List<KnowledgeDocument> documents = knowledgeDocumentMapper.selectList(
            new LambdaQueryWrapper<KnowledgeDocument>()
                .eq(KnowledgeDocument::getStatus, "ACTIVE")
        );
        List<DocumentChunk> chunks = documents.stream()
            .flatMap(document -> documentSplitter.split(document).stream())
            .toList();
        vectorStoreService.rebuild(chunks);
        indexBuilt.set(true);
    }

    private void ensureIndexReady() {
        if (indexBuilt.get()) {
            return;
        }
        rebuildIndex();
    }

    private KnowledgeDocument toKnowledgeDocument(DocumentChunk chunk) {
        KnowledgeDocument document = new KnowledgeDocument();
        document.setId(chunk.getDocumentId());
        document.setTitle(chunk.getTitle());
        document.setCategory(chunk.getCategory());
        document.setContent(chunk.getContent());
        document.setSource(chunk.getSource());
        document.setStatus("ACTIVE");
        return document;
    }
}
