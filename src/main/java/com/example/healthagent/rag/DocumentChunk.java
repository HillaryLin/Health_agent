package com.example.healthagent.rag;

import lombok.Builder;
import lombok.Value;

@Value
@Builder
public class DocumentChunk {

    Long documentId;
    String title;
    String category;
    String content;
    String source;
    int chunkIndex;
}
