package com.example.healthagent.memory;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import lombok.Data;

@Data
public class SessionMemorySummary {

    private String summary;
    private List<String> keyTopics;
    private List<String> keyConclusions;
    private List<String> recommendedActions;
    private Map<String, String> topicSummaries;
    private LocalDateTime updatedAt;
}
