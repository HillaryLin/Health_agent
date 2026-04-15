package com.example.healthagent.service;

import com.example.healthagent.entity.KnowledgeDocument;
import java.util.List;

public interface RagService {

    List<KnowledgeDocument> searchKnowledge(String query, Integer limit);
}
