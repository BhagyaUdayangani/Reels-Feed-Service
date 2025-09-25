package com.highlight.post.service;

import com.highlight.post.entity.request.LikeRequest;
import com.highlight.post.entity.request.ShareRequestDto;
import com.highlight.post.enums.UserRole;
import reactor.core.publisher.Mono;

import java.util.Set;

public interface ReelFeedService {

    void processImpressionMessage(Set<Long> impressionRequest, String authUserId);

    Mono<Void> processLikeWeight(LikeRequest likeRequest, String authUserId, UserRole userType);

    Mono<Void> processShareWeight(ShareRequestDto shareRequest, String authUserId);

}
