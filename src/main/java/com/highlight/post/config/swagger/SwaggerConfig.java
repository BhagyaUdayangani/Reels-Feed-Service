package com.highlight.post.config.swagger;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Highlight Reels API",
                version = "1.0",
                description = "API documentation for Highlight Reels application"
        )
)
public class SwaggerConfig {
    // Additional configuration can be added here if needed
}
