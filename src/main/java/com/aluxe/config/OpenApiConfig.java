package com.aluxe.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI aluxeOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Aluxe API")
                .description("API REST del backend de Aluxe")
                .version("v1"));
    }
}
