package com.example.healthagent.rag;

import java.util.List;

public interface VectorStoreService {

    void rebuild(List<DocumentChunk> chunks);

    List<VectorSearchResult> search(double[] queryVector, int limit);

    boolean isReady();
}
