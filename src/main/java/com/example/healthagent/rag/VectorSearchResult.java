package com.example.healthagent.rag;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class VectorSearchResult {

    DocumentChunk chunk;
    double score;
}
