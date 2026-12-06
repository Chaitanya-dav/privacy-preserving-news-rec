package com.example.newsrec.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI newsRecOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Privacy-Preserving Social-News Platform API")
                        .version("1.0.0")
                        .description("Spring Boot application backend orchestrating MongoDB social persistence and Python Flask multimodal recommendation inference."));
    }
}

