package com.example.healthagent.memory;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class ConversationCompressor implements ConversationMemoryCompressor {

    private static final int MAX_TOPICS = 6;
    private static final int MAX_CONCLUSIONS = 4;
    private static final int MAX_ACTIONS = 4;
    private static final int MAX_LINE_LENGTH = 72;
    private static final int MAX_TOPIC_SUMMARIES = 8;

    @Override
    public SessionMemorySummary compress(SessionMemorySummary existingSummary, List<ShortTermConversationTurn> overflowTurns) {
        if ((existingSummary == null || isEmpty(existingSummary)) && (overflowTurns == null || overflowTurns.isEmpty())) {
            return null;
        }

        List<String> keyTopics = mergeWithCap(
            existingSummary == null ? List.of() : existingSummary.getKeyTopics(),
            extractTopics(overflowTurns),
            MAX_TOPICS
        );
        List<String> keyConclusions = mergeWithCap(
            existingSummary == null ? List.of() : existingSummary.getKeyConclusions(),
            extractConclusions(overflowTurns),
            MAX_CONCLUSIONS
        );
        List<String> recommendedActions = mergeWithCap(
            existingSummary == null ? List.of() : existingSummary.getRecommendedActions(),
            extractActions(overflowTurns),
            MAX_ACTIONS
        );

        SessionMemorySummary summary = new SessionMemorySummary();
        summary.setKeyTopics(keyTopics);
        summary.setKeyConclusions(keyConclusions);
        summary.setRecommendedActions(recommendedActions);
        summary.setTopicSummaries(buildTopicSummaries(existingSummary, overflowTurns));
        summary.setSummary(buildSummaryText(keyTopics, keyConclusions, recommendedActions));
        summary.setUpdatedAt(LocalDateTime.now());
        return summary;
    }

    private boolean isEmpty(SessionMemorySummary summary) {
        return (summary.getKeyTopics() == null || summary.getKeyTopics().isEmpty())
            && (summary.getKeyConclusions() == null || summary.getKeyConclusions().isEmpty())
            && (summary.getRecommendedActions() == null || summary.getRecommendedActions().isEmpty())
            && !StringUtils.hasText(summary.getSummary());
    }

    private List<String> extractTopics(List<ShortTermConversationTurn> turns) {
        Set<String> topics = new LinkedHashSet<>();
        if (turns == null) {
            return List.of();
        }
        for (ShortTermConversationTurn turn : turns) {
            if (turn != null && StringUtils.hasText(turn.getTopic())) {
                topics.add(turn.getTopic());
            }
        }
        return new ArrayList<>(topics);
    }

    private List<String> extractConclusions(List<ShortTermConversationTurn> turns) {
        List<String> conclusions = new ArrayList<>();
        if (turns == null) {
            return conclusions;
        }
        for (ShortTermConversationTurn turn : turns) {
            if (turn == null || !"assistant".equals(turn.getRole()) || !StringUtils.hasText(turn.getContent())) {
                continue;
            }
            if ("trend_analysis".equals(turn.getIntent())
                || "health_qa".equals(turn.getIntent())
                || "follow_up".equals(turn.getIntent())) {
                conclusions.add(truncate(turn.getContent()));
            }
        }
        return conclusions;
    }

    private List<String> extractActions(List<ShortTermConversationTurn> turns) {
        List<String> actions = new ArrayList<>();
        if (turns == null) {
            return actions;
        }
        for (ShortTermConversationTurn turn : turns) {
            if (turn == null || !"assistant".equals(turn.getRole()) || !StringUtils.hasText(turn.getContent())) {
                continue;
            }
            if ("reminder_create".equals(turn.getIntent())
                || turn.getContent().contains("提醒")
                || turn.getContent().contains("建议")) {
                actions.add(truncate(turn.getContent()));
            }
        }
        return actions;
    }

    private Map<String, String> buildTopicSummaries(SessionMemorySummary existingSummary, List<ShortTermConversationTurn> turns) {
        Map<String, List<String>> grouped = groupTurnsByTopic(turns);
        Map<String, String> topicSummaries = new LinkedHashMap<>();
        if (existingSummary != null && existingSummary.getTopicSummaries() != null) {
            topicSummaries.putAll(existingSummary.getTopicSummaries());
        }
        for (Map.Entry<String, List<String>> entry : grouped.entrySet()) {
            String topic = entry.getKey();
            String currentSummary = topicSummaries.get(topic);
            List<String> snippets = entry.getValue();
            topicSummaries.put(topic, buildTopicSummaryText(topic, currentSummary, snippets));
        }
        if (topicSummaries.size() <= MAX_TOPIC_SUMMARIES) {
            return topicSummaries;
        }
        List<Map.Entry<String, String>> entries = new ArrayList<>(topicSummaries.entrySet());
        Map<String, String> trimmed = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : entries.subList(entries.size() - MAX_TOPIC_SUMMARIES, entries.size())) {
            trimmed.put(entry.getKey(), entry.getValue());
        }
        return trimmed;
    }

    private Map<String, List<String>> groupTurnsByTopic(List<ShortTermConversationTurn> turns) {
        Map<String, List<String>> grouped = new LinkedHashMap<>();
        if (turns == null) {
            return grouped;
        }
        for (ShortTermConversationTurn turn : turns) {
            if (turn == null || !StringUtils.hasText(turn.getTopic()) || !StringUtils.hasText(turn.getContent())) {
                continue;
            }
            grouped.computeIfAbsent(turn.getTopic(), ignored -> new ArrayList<>())
                .add("[" + turn.getRole() + "] " + truncate(turn.getContent()));
        }
        return grouped;
    }

    private String buildTopicSummaryText(String topic, String currentSummary, List<String> snippets) {
        List<String> lines = new ArrayList<>();
        if (StringUtils.hasText(currentSummary)) {
            lines.add(currentSummary.replaceAll("\\s+", " ").trim());
        }
        if (snippets != null) {
            lines.addAll(snippets);
        }
        int start = Math.max(0, lines.size() - 4);
        return "主题 " + topic + " 的历史摘要：" + String.join("；", lines.subList(start, lines.size()));
    }

    private List<String> mergeWithCap(List<String> existingItems, List<String> newItems, int maxSize) {
        List<String> merged = new ArrayList<>();
        addUnique(merged, existingItems);
        addUnique(merged, newItems);
        if (merged.size() <= maxSize) {
            return merged;
        }
        return new ArrayList<>(merged.subList(merged.size() - maxSize, merged.size()));
    }

    private void addUnique(List<String> target, List<String> source) {
        if (source == null) {
            return;
        }
        for (String item : source) {
            if (StringUtils.hasText(item) && !target.contains(item)) {
                target.add(item);
            }
        }
    }

    private String truncate(String content) {
        String normalized = content.replaceAll("\\s+", " ").trim();
        if (normalized.length() <= MAX_LINE_LENGTH) {
            return normalized;
        }
        return normalized.substring(0, MAX_LINE_LENGTH) + "...";
    }

    private String buildSummaryText(
        List<String> keyTopics,
        List<String> keyConclusions,
        List<String> recommendedActions
    ) {
        StringBuilder builder = new StringBuilder();
        if (keyTopics != null && !keyTopics.isEmpty()) {
            builder.append("最近讨论主题：").append(String.join("、", keyTopics));
        }
        if (keyConclusions != null && !keyConclusions.isEmpty()) {
            if (builder.length() > 0) {
                builder.append("\n");
            }
            builder.append("已形成的关键结论：");
            for (String conclusion : keyConclusions) {
                builder.append("\n- ").append(conclusion);
            }
        }
        if (recommendedActions != null && !recommendedActions.isEmpty()) {
            if (builder.length() > 0) {
                builder.append("\n");
            }
            builder.append("已给出的建议或任务：");
            for (String action : recommendedActions) {
                builder.append("\n- ").append(action);
            }
        }
        if (builder.length() == 0) {
            return "当前没有可用的历史摘要。";
        }
        return builder.toString();
    }
}
