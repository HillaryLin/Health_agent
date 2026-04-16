package com.example.healthagent.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.healthagent.entity.KnowledgeDocument;
import com.example.healthagent.mapper.KnowledgeDocumentMapper;
import com.example.healthagent.rag.RagRetriever;
import com.example.healthagent.service.RagService;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class RagServiceImpl implements RagService {

    private final KnowledgeDocumentMapper knowledgeDocumentMapper;
    private final RagRetriever ragRetriever;

    @Override
    public List<KnowledgeDocument> searchKnowledge(String query, Integer limit) {
        if (!StringUtils.hasText(query)) {
            return Collections.emptyList();
        }
        int safeLimit = limit == null || limit <= 0 ? 5 : Math.min(limit, 20);
        List<KnowledgeDocument> vectorDocuments = searchByVector(query, safeLimit);
        if (!vectorDocuments.isEmpty()) {
            return vectorDocuments;
        }

        List<KnowledgeDocument> documents = knowledgeDocumentMapper.selectList(
            new LambdaQueryWrapper<KnowledgeDocument>()
                .eq(KnowledgeDocument::getStatus, "ACTIVE")
        );

        String normalizedQuery = query.trim().toLowerCase(Locale.ROOT);
        String category = detectCategory(normalizedQuery);
        List<String> keywords = extractKeywords(normalizedQuery);

        List<KnowledgeDocument> rankedDocuments = documents.stream()
            .map(document -> Map.entry(document, calculateScore(document, normalizedQuery, category, keywords)))
            .filter(entry -> entry.getValue() > 0)
            .sorted(Map.Entry.<KnowledgeDocument, Integer>comparingByValue(Comparator.reverseOrder()))
            .map(Map.Entry::getKey)
            .limit(safeLimit)
            .toList();

        if (!rankedDocuments.isEmpty()) {
            return rankedDocuments;
        }

        if (StringUtils.hasText(category)) {
            return documents.stream()
                .filter(document -> category.equalsIgnoreCase(document.getCategory()))
                .limit(safeLimit)
                .toList();
        }

        return documents.stream().limit(safeLimit).toList();
    }

    private List<KnowledgeDocument> searchByVector(String query, int safeLimit) {
        try {
            return ragRetriever.retrieve(query, safeLimit);
        } catch (RuntimeException ex) {
            return Collections.emptyList();
        }
    }

    private int calculateScore(
        KnowledgeDocument document,
        String normalizedQuery,
        String category,
        List<String> keywords
    ) {
        int score = 0;
        String title = safeLowerCase(document.getTitle());
        String content = safeLowerCase(document.getContent());
        String documentCategory = safeLowerCase(document.getCategory());

        if (StringUtils.hasText(category) && category.equalsIgnoreCase(document.getCategory())) {
            score += 10;
        }

        for (String keyword : keywords) {
            if (title.contains(keyword)) {
                score += 6;
            }
            if (content.contains(keyword)) {
                score += 4;
            }
            if (documentCategory.contains(keyword)) {
                score += 3;
            }
        }

        if (title.contains(normalizedQuery)) {
            score += 8;
        }
        if (content.contains(normalizedQuery)) {
            score += 6;
        }

        return score;
    }

    private String detectCategory(String normalizedQuery) {
        if (normalizedQuery.contains("睡眠") || normalizedQuery.contains("失眠") || normalizedQuery.contains("深睡")) {
            return "sleep";
        }
        if (normalizedQuery.contains("心率") || normalizedQuery.contains("静息心率")) {
            return "heart_rate";
        }
        if (normalizedQuery.contains("血氧") || normalizedQuery.contains("spo2")) {
            return "spo2";
        }
        if (normalizedQuery.contains("运动") || normalizedQuery.contains("活动") || normalizedQuery.contains("步数")) {
            return "exercise";
        }
        return null;
    }

    private List<String> extractKeywords(String normalizedQuery) {
        Set<String> keywords = new LinkedHashSet<>();

        addKeywordIfPresent(keywords, normalizedQuery, "睡眠");
        addKeywordIfPresent(keywords, normalizedQuery, "失眠");
        addKeywordIfPresent(keywords, normalizedQuery, "深睡");
        addKeywordIfPresent(keywords, normalizedQuery, "心率");
        addKeywordIfPresent(keywords, normalizedQuery, "静息心率");
        addKeywordIfPresent(keywords, normalizedQuery, "血氧");
        addKeywordIfPresent(keywords, normalizedQuery, "偏低");
        addKeywordIfPresent(keywords, normalizedQuery, "偏高");
        addKeywordIfPresent(keywords, normalizedQuery, "活动");
        addKeywordIfPresent(keywords, normalizedQuery, "运动");
        addKeywordIfPresent(keywords, normalizedQuery, "步数");
        addKeywordIfPresent(keywords, normalizedQuery, "咖啡因");
        addKeywordIfPresent(keywords, normalizedQuery, "疲劳");
        addKeywordIfPresent(keywords, normalizedQuery, "恢复");
        addKeywordIfPresent(keywords, normalizedQuery, "作息");
        addKeywordIfPresent(keywords, normalizedQuery, "注意");
        addKeywordIfPresent(keywords, normalizedQuery, "建议");

        if (keywords.isEmpty()) {
            keywords.add(normalizedQuery);
        }

        return List.copyOf(keywords);
    }

    private void addKeywordIfPresent(Set<String> keywords, String normalizedQuery, String keyword) {
        if (normalizedQuery.contains(keyword)) {
            keywords.add(keyword);
        }
    }

    private String safeLowerCase(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT);
    }
}
