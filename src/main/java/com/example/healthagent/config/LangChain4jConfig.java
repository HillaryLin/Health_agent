package com.example.healthagent.config;

import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Conditional;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.util.StringUtils;

@Configuration
public class LangChain4jConfig {

    @Bean("generalChatModel")
    @Conditional(OpenAiApiKeyPresentCondition.class)
    public ChatModel generalChatModel(
        @Value("${health-agent.ai.base-url}") String baseUrl,
        @Value("${health-agent.ai.model-name}") String modelName,
        @Value("${health-agent.ai.api-key}") String apiKey,
        @Value("${health-agent.ai.temperature:0.7}") Double temperature
    ) {
        return OpenAiChatModel.builder()
            .baseUrl(baseUrl)
            .apiKey(apiKey)
            .modelName(modelName)
            .temperature(temperature)
            .maxRetries(1)
            .logRequests(false)
            .logResponses(false)
            .build();
    }

    static class OpenAiApiKeyPresentCondition implements Condition {

        @Override
        public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
            boolean enabled = context.getEnvironment().getProperty("health-agent.ai.enabled", Boolean.class, true);
            String apiKey = context.getEnvironment().getProperty("health-agent.ai.api-key");
            return enabled && StringUtils.hasText(apiKey);
        }
    }
}
