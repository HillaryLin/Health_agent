package com.example.healthagent.rag;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class InMemoryVectorStoreService implements VectorStoreService {

    private static final double MIN_SCORE = 0.05;

    private final EmbeddingService embeddingService;

    private volatile List<VectorEntry> entries = List.of();

    @Override
    public synchronized void rebuild(List<DocumentChunk> chunks) {
        if (chunks == null || chunks.isEmpty()) {
            entries = List.of();
            return;
        }

        List<VectorEntry> newEntries = new ArrayList<>();
        for (DocumentChunk chunk : chunks) {
            String searchableText = safeText(chunk.getTitle())
                + "\n" + safeText(chunk.getCategory())
                + "\n" + safeText(chunk.getContent());
            newEntries.add(new VectorEntry(chunk, embeddingService.embed(searchableText)));
        }
        entries = List.copyOf(newEntries);
    }

    @Override
    public List<VectorSearchResult> search(double[] queryVector, int limit) {
        if (!isReady() || queryVector == null || queryVector.length == 0 || limit <= 0) {
            return List.of();
        }

        return entries.stream()
            .map(entry -> VectorSearchResult.builder()
                .chunk(entry.chunk())
                .score(cosineSimilarity(queryVector, entry.vector()))
                .build())
            .filter(result -> result.getScore() >= MIN_SCORE)
            .sorted(Comparator.comparingDouble(VectorSearchResult::getScore).reversed())
            .limit(limit)
            .toList();
    }

    @Override
    public boolean isReady() {
        return !entries.isEmpty();
    }

    private double cosineSimilarity(double[] left, double[] right) {
        int length = Math.min(left.length, right.length);
        double dot = 0.0;
        double leftNorm = 0.0;
        double rightNorm = 0.0;

        for (int index = 0; index < length; index++) {
            dot += left[index] * right[index];
            leftNorm += left[index] * left[index];
            rightNorm += right[index] * right[index];
        }

        if (leftNorm == 0.0 || rightNorm == 0.0) {
            return 0.0;
        }
        return dot / (Math.sqrt(leftNorm) * Math.sqrt(rightNorm));
    }

    private String safeText(String text) {
        return text == null ? "" : text;
    }

    private record VectorEntry(DocumentChunk chunk, double[] vector) {
    }
}
