package com.example.healthagent.agent.tool;

import com.example.healthagent.entity.KnowledgeDocument;
import com.example.healthagent.service.RagService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RagToolImpl implements RagTool {

    private final RagService ragService;

    @Override
    public List<KnowledgeDocument> searchKnowledge(String query, int limit) {
        return ragService.searchKnowledge(query, limit);
    }
}
