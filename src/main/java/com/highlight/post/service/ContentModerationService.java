package com.highlight.post.service;

import reactor.core.publisher.Mono;

import java.util.List;

public interface ContentModerationService {

    Mono<Boolean> checkContentModeration(String contentModerationText);
    Mono<Boolean> checkContentModeration(List<String> contentModerationTexts);

}
