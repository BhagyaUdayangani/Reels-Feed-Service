package com.highlight.post.service;

import com.highlight.post.entity.request.queue.AddRequestDto;
import com.highlight.post.entity.request.queue.GetReelsDto;
import com.highlight.post.entity.response.CommonResponse;
import reactor.core.publisher.Mono;

import java.security.Principal;

public interface ReelsQueueService {

    Mono<CommonResponse> getReelsForUser(GetReelsDto userRequestDto, Principal principal, String token);

    Mono<CommonResponse> addReelsInQueues(AddRequestDto highlightRequestDto, Principal principal);

}
