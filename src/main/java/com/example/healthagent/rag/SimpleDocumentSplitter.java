package com.example.healthagent.rag;

import com.example.healthagent.entity.KnowledgeDocument;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class SimpleDocumentSplitter implements DocumentSplitter {

    private static final int MAX_CHUNK_LENGTH = 220;
    private static final int OVERLAP_LENGTH = 40;

    @Override
    public List<DocumentChunk> split(KnowledgeDocument document) {
        if (document == null || !StringUtils.hasText(document.getContent())) {
            return List.of();
        }

        String content = document.getContent().trim();
        List<DocumentChunk> chunks = new ArrayList<>();
        int start = 0;
        int chunkIndex = 0;

        while (start < content.length()) {
            int end = findChunkEnd(content, start);
            String chunkContent = content.substring(start, end).trim();
            if (StringUtils.hasText(chunkContent)) {
                chunks.add(DocumentChunk.builder()
                    .documentId(document.getId())
                    .title(document.getTitle())
                    .category(document.getCategory())
                    .content(chunkContent)
                    .source(document.getSource())
                    .chunkIndex(chunkIndex++)
                    .build());
            }

            if (end >= content.length()) {
                break;
            }
            start = Math.max(end - OVERLAP_LENGTH, start + 1);
        }

        return chunks;
    }

    private int findChunkEnd(String content, int start) {
        int hardEnd = Math.min(start + MAX_CHUNK_LENGTH, content.length());
        if (hardEnd >= content.length()) {
            return content.length();
        }

        for (int index = hardEnd; index > start + MAX_CHUNK_LENGTH / 2; index--) {
            char current = content.charAt(index - 1);
            if (current == '。' || current == '！' || current == '？' || current == '\n'
                || current == ';' || current == '；') {
                return index;
            }
        }
        return hardEnd;
    }
}
