package com.example.healthagent;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.healthagent.config.MemoryCompressionConfig;
import com.example.healthagent.memory.ConversationCompressor;
import com.example.healthagent.memory.ConversationMemoryCompressor;
import com.example.healthagent.memory.ModelBasedConversationCompressor;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

class MemoryCompressionConfigTests {

    private final MemoryCompressionConfig config = new MemoryCompressionConfig();

    @Test
    void shouldReturnRuleBasedCompressorWhenModeIsRule() {
        ConversationCompressor ruleCompressor = new ConversationCompressor();
        ModelBasedConversationCompressor modelCompressor = new ModelBasedConversationCompressor(
            new EmptyChatModelProvider(),
            new ObjectMapper(),
            ruleCompressor
        );

        ConversationMemoryCompressor compressor = config.conversationMemoryCompressor(
            "rule",
            ruleCompressor,
            modelCompressor
        );

        assertThat(compressor).isSameAs(ruleCompressor);
    }

    @Test
    void shouldReturnModelBasedCompressorWhenModeIsModel() {
        ConversationCompressor ruleCompressor = new ConversationCompressor();
        ModelBasedConversationCompressor modelCompressor = new ModelBasedConversationCompressor(
            new EmptyChatModelProvider(),
            new ObjectMapper(),
            ruleCompressor
        );

        ConversationMemoryCompressor compressor = config.conversationMemoryCompressor(
            "model",
            ruleCompressor,
            modelCompressor
        );

        assertThat(compressor).isSameAs(modelCompressor);
    }

    static class EmptyChatModelProvider implements ObjectProvider<dev.langchain4j.model.chat.ChatModel> {

        @Override
        public dev.langchain4j.model.chat.ChatModel getObject(Object... args) {
            return null;
        }

        @Override
        public dev.langchain4j.model.chat.ChatModel getIfAvailable() {
            return null;
        }

        @Override
        public dev.langchain4j.model.chat.ChatModel getIfUnique() {
            return null;
        }

        @Override
        public dev.langchain4j.model.chat.ChatModel getObject() {
            return null;
        }

        @Override
        public java.util.Iterator<dev.langchain4j.model.chat.ChatModel> iterator() {
            return java.util.List.<dev.langchain4j.model.chat.ChatModel>of().iterator();
        }
    }
}
