package com.example.healthagent.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI healthAgentOpenApi() {
        return new OpenAPI()
            .info(new Info()
                .title("Health Agent API")
                .description("基于智能穿戴数据的个人健康管理 Agent 后端接口")
                .version("v1")
                .contact(new Contact().name("Health Agent Project")));
    }
}
