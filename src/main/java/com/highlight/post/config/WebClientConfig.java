package com.highlight.post.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.ExchangeStrategies;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {

    @Value("${user.service.base.url}")
    private String baseUrl;

    @Value("${post.queue.service.base.url}")
    private String postQueueBaseUrl;

    @Value("${content.service.content_moderation}")
    private String contentModerationBaseUrl;


    private static final int MAX_IN_MEMORY_SIZE = 16 * 1024 * 1024; // 16 MB

    private WebClient createWebClient(String baseUrl) {
        ExchangeStrategies strategies = ExchangeStrategies.builder()
                .codecs(configurer -> configurer
                        .defaultCodecs()
                        .maxInMemorySize(MAX_IN_MEMORY_SIZE))
                .build();

        return WebClient.builder()
                .baseUrl(baseUrl)
                .exchangeStrategies(strategies)
                .build();
    }

    @Bean
    public WebClient webClient() {
        return createWebClient(baseUrl);
    }

    @Bean(name = "postQueueWebClient")
    public WebClient postQueueWebClient() {
        return createWebClient(postQueueBaseUrl);
    }

    @Bean(name = "contentModerationWebClient")
    public WebClient contentModerationWebClient() {
        return createWebClient(contentModerationBaseUrl);
    }

}