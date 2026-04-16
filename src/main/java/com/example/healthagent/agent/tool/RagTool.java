package com.example.healthagent.agent.tool;

import com.example.healthagent.entity.KnowledgeDocument;
import java.util.List;

public interface RagTool {

    List<KnowledgeDocument> searchKnowledge(String query, int limit);
}
