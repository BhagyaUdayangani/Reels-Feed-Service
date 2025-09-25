package com.highlight.post.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.highlight.post.dto.ModerationRequest;
import com.highlight.post.dto.ModerationResponse;
import com.highlight.post.entity.response.CommonResponse;
import com.highlight.post.service.ContentModerationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;

@Slf4j
@Service
public class ContentModerationServiceImpl implements ContentModerationService {

    private final WebClient contentModerationWebClient;

    @Value("${content.method.check.content}")
    private String contentModerationUrl;

    @Value("${content.method.check.contents}")
    private String contentModerationUrlForContents;

    public ContentModerationServiceImpl(@Qualifier("contentModerationWebClient") WebClient contentModerationWebClient) {
        this.contentModerationWebClient = contentModerationWebClient;
    }

    private Mono<CommonResponse> callExternalService(ModerationRequest moderationRequest, String url) {
        return contentModerationWebClient
                .post()
                .uri(url)
                .contentType(MediaType.APPLICATION_JSON)
                .body(BodyInserters.fromValue(moderationRequest))
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<CommonResponse>() {})
                .onErrorMap(ex -> {
                    log.error("An error occurred during the external service call for content moderation. Exception details: {}", ex.getMessage(), ex);
                    return new RuntimeException("External service call failed", ex);
                });
    }

    @Override
    public Mono<Boolean> checkContentModeration(String contentModerationText) {
        if(contentModerationText != null && !contentModerationText.isEmpty()) {
            ModerationRequest moderationRequest = ModerationRequest.builder().text(contentModerationText).build();
            return performContentModerationCheck(moderationRequest, contentModerationUrl);
        } else {
            return Mono.just(false);
        }
    }

    @Override
    public Mono<Boolean> checkContentModeration(List<String> contentModerationTexts) {
        if (contentModerationTexts != null && !contentModerationTexts.isEmpty()) {
            // Filter out null elements from the list
            List<String> filteredTexts = contentModerationTexts.stream()
                    .filter(Objects::nonNull)
                    .toList();

            if (!filteredTexts.isEmpty()) {
                ModerationRequest moderationRequest = ModerationRequest.builder().texts(filteredTexts).build();
                return performContentModerationCheck(moderationRequest, contentModerationUrlForContents);
            }
        }
        // Return false if the list is null, empty, or contains only nulls
        return Mono.just(false);
    }

    private Mono<Boolean> performContentModerationCheck(ModerationRequest moderationRequest, String url) {
        return callExternalService(moderationRequest, url)
                .flatMap(commonResponse -> {
                    Object responseData = commonResponse.getData();
                    if (responseData instanceof LinkedHashMap<?, ?>) {
                        try {
                            // Deserialize the response using ObjectMapper
                            ModerationResponse moderationResponse = new ObjectMapper()
                                    .convertValue(responseData, ModerationResponse.class);
                            return Mono.just(moderationResponse.isFlagged());
                        } catch (IllegalArgumentException e) {
                            log.error("Failed to parse content moderation response", e);
                            return Mono.error(new IllegalArgumentException("Invalid moderation response format", e));
                        }
                    } else {
                        log.error("Unexpected response type: {}", responseData.getClass().getName());
                        return Mono.error(new IllegalStateException("Invalid content moderation response type"));
                    }
                })
                .onErrorResume(e -> {
                    log.error("Content moderation check failed for request: {}", moderationRequest, e);
                    return Mono.just(false); // Default to "not flagged" on failure
                });
    }

}
