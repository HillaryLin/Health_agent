package com.example.healthagent.rag;

import com.example.healthagent.entity.KnowledgeDocument;
import java.util.List;

public interface DocumentSplitter {

    List<DocumentChunk> split(KnowledgeDocument document);
}
