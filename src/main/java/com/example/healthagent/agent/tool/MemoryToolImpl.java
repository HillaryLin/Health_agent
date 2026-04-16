package com.example.healthagent.agent.tool;

import com.example.healthagent.entity.LongTermMemory;
import com.example.healthagent.memory.ShortTermConversationTurn;
import com.example.healthagent.memory.SessionMemorySummary;
import com.example.healthagent.service.LongTermMemoryService;
import com.example.healthagent.service.ShortTermMemoryService;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@RequiredArgsConstructor
public class MemoryToolImpl implements MemoryTool {

    private final ShortTermMemoryService shortTermMemoryService;
    private final LongTermMemoryService longTermMemoryService;

    @Override
    public List<ShortTermConversationTurn> getRecentConversation(String sessionId) {
        return shortTermMemoryService.getRecentConversation(sessionId);
    }

    @Override
    public SessionMemorySummary getConversationSummary(String sessionId) {
        return shortTermMemoryService.getConversationSummary(sessionId);
    }

    @Override
    public String getTopicSummary(String sessionId, String topic) {
        return shortTermMemoryService.getTopicSummary(sessionId, topic);
    }

    @Override
    public void appendConversationTurns(String sessionId, List<ShortTermConversationTurn> turns) {
        shortTermMemoryService.appendConversationTurns(sessionId, turns);
    }

    @Override
    public List<String> getLongTermMemoryContext(Long userId, String promptTopic) {
        if (userId == null) {
            return List.of();
        }
        List<LongTermMemory> memories = longTermMemoryService.listMemories(userId);
        if (memories == null || memories.isEmpty()) {
            return List.of();
        }

        Map<String, String> selected = new LinkedHashMap<>();
        for (LongTermMemory memory : memories) {
            if (memory == null || !StringUtils.hasText(memory.getMemoryKey()) || !StringUtils.hasText(memory.getMemoryValue())) {
                continue;
            }
            String key = memory.getMemoryKey();
            if ("primary_goal".equals(key)
                || "preferred_summary_style".equals(key)
                || "focus_metric".equals(key)
                || (StringUtils.hasText(promptTopic) && ("last_conclusion_" + promptTopic).equals(key))) {
                selected.putIfAbsent(key, memory.getMemoryValue());
            }
        }

        List<String> context = new ArrayList<>();
        if (selected.containsKey("primary_goal")) {
            context.add("用户长期健康目标：" + selected.get("primary_goal"));
        }
        if (selected.containsKey("preferred_summary_style")) {
            context.add("用户偏好的总结风格：" + selected.get("preferred_summary_style"));
        }
        if (selected.containsKey("focus_metric")) {
            context.add("用户长期关注的指标：" + selected.get("focus_metric"));
        }
        if (StringUtils.hasText(promptTopic) && selected.containsKey("last_conclusion_" + promptTopic)) {
            context.add("该主题最近一次重要结论：" + selected.get("last_conclusion_" + promptTopic));
        }
        return context;
    }

    @Override
    public String getMemoryValue(Long userId, String memoryKey) {
        return longTermMemoryService.getMemoryValue(userId, memoryKey);
    }

    @Override
    public LongTermMemory upsertMemory(Long userId, String memoryType, String memoryKey, String memoryValue, String source) {
        return longTermMemoryService.upsertMemory(userId, memoryType, memoryKey, memoryValue, source);
    }
}
