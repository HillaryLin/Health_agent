package com.example.healthagent;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.healthagent.agent.tool.RagToolImpl;
import com.example.healthagent.entity.KnowledgeDocument;
import com.example.healthagent.service.RagService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RagToolImplTests {

    @Mock
    private RagService ragService;

    private RagToolImpl ragTool;

    @BeforeEach
    void setUp() {
        ragTool = new RagToolImpl(ragService);
    }

    @Test
    void shouldDelegateSearchKnowledgeToRagService() {
        when(ragService.searchKnowledge("血氧", 3)).thenReturn(List.of(new KnowledgeDocument()));

        List<KnowledgeDocument> actual = ragTool.searchKnowledge("血氧", 3);

        assertThat(actual).hasSize(1);
        verify(ragService).searchKnowledge("血氧", 3);
    }
}
