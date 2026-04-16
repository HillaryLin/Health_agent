package com.example.healthagent.config;

import com.example.healthagent.memory.ConversationCompressor;
import com.example.healthagent.memory.ConversationMemoryCompressor;
import com.example.healthagent.memory.ModelBasedConversationCompressor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
public class MemoryCompressionConfig {

    @Bean
    @Primary
    public ConversationMemoryCompressor conversationMemoryCompressor(
        @Value("${health-agent.memory.short-term.compression-mode:rule}") String compressionMode,
        ConversationCompressor ruleBasedConversationCompressor,
        ModelBasedConversationCompressor modelBasedConversationCompressor
    ) {
        if ("model".equalsIgnoreCase(compressionMode)) {
            return modelBasedConversationCompressor;
        }
        return ruleBasedConversationCompressor;
    }
}
