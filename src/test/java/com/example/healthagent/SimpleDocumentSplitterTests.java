package com.example.healthagent;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.healthagent.entity.KnowledgeDocument;
import com.example.healthagent.rag.DocumentChunk;
import com.example.healthagent.rag.SimpleDocumentSplitter;
import java.util.List;
import org.junit.jupiter.api.Test;

class SimpleDocumentSplitterTests {

    private final SimpleDocumentSplitter splitter = new SimpleDocumentSplitter();

    @Test
    void shouldKeepShortDocumentAsSingleChunk() {
        KnowledgeDocument document = knowledgeDocument("睡眠规则", "sleep", "连续3天睡眠小于6小时，系统认为存在睡眠不足风险。");

        List<DocumentChunk> chunks = splitter.split(document);

        assertThat(chunks).hasSize(1);
        assertThat(chunks.get(0).getTitle()).isEqualTo("睡眠规则");
        assertThat(chunks.get(0).getContent()).contains("睡眠不足");
    }

    @Test
    void shouldSplitLongDocumentIntoMultipleChunks() {
        KnowledgeDocument document = knowledgeDocument("睡眠建议模板", "sleep", """
            睡眠建议应优先围绕规律作息、减少晚间咖啡因、降低睡前屏幕暴露、保持卧室安静和黑暗来组织。
            当用户连续多天睡眠不足时，可以建议先创建睡前提醒，并观察一周趋势。
            Agent 只能提供健康管理辅助，不输出医疗诊断，不把短期睡眠不足直接解释成疾病。
            睡眠建议应优先围绕规律作息、减少晚间咖啡因、降低睡前屏幕暴露、保持卧室安静和黑暗来组织。
            当用户连续多天睡眠不足时，可以建议先创建睡前提醒，并观察一周趋势。
            Agent 只能提供健康管理辅助，不输出医疗诊断，不把短期睡眠不足直接解释成疾病。
            """);

        List<DocumentChunk> chunks = splitter.split(document);

        assertThat(chunks).hasSizeGreaterThan(1);
        assertThat(chunks)
            .extracting(DocumentChunk::getChunkIndex)
            .containsSequence(0, 1);
    }

    private KnowledgeDocument knowledgeDocument(String title, String category, String content) {
        KnowledgeDocument document = new KnowledgeDocument();
        document.setId(1L);
        document.setTitle(title);
        document.setCategory(category);
        document.setContent(content);
        document.setSource("test");
        document.setStatus("ACTIVE");
        return document;
    }
}
