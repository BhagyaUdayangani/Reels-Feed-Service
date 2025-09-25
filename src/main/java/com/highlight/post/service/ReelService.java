package com.highlight.post.service;

import com.highlight.post.dto.*;
import com.highlight.post.entity.request.*;
import com.highlight.post.entity.response.CommonResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public interface ReelService {


    Mono<CommonResponse> likeReels(LikeRequestDto likeRequestDto,Principal principal, String token);

    Mono<CommonResponse> actionReels(ActionRequestDto actionRequestDto);

    Mono<CommonResponse> shareReels(ShareRequestDto shareRequestDto,Principal principal, String token);

    Mono<CommonResponse> getReels(Pageable pageable, Principal principal,String token);

    Mono<CommonResponse> getIdReel(HighlightsDto highlightsDto, Principal principal, String token);

    Mono<PostResponse> findAllReels(Pageable pageable, String token);

    Mono<CommonResponse> getPersonalReels(Principal principal, String token);

    Mono<CommonResponse> getOtherUserReels(UserRequestDto userRequestDto,Principal principal, String token);

    Mono<CommonResponse> getPersonalReelsForProfile(Principal principal, String token);

    Mono<CommonResponse> getOtherUserReelsForProfile(UserRequestDto userRequestDto,Principal principal, String token);

    Mono<CommonResponse> deleteReels(DeleteRequestDto deleteRequestDto, Principal principal, String token);

    Mono<CommonResponse> saveReels(CreateReelsDto createReelsDto, Principal principal,String token, Boolean isShared);

    Mono<CommonResponse> getLikes(Long id, Principal principal, Pageable pageable);

    Mono<CommonResponse> getActions(GetActionRequestDto getActionRequestDto, Principal principal, Pageable pageable);

    Mono<CommonResponse> getShare(Long id, Principal principal, Pageable pageable);

    Mono<Map<Long, String>> getReelsByIds(Set<Long> postIds);

    Mono<CommonResponse> updateIsPin(IsPinRequest isPinRequest, Principal principal);

    Mono<CommonResponse> updateReels(UpdateReelsDto updateReelsDto, Principal principal, String token);
}
