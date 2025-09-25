package com.highlight.post.controller;

import com.highlight.post.annotation.CurrentUser;
import com.highlight.post.annotation.TrackExecutionTime;
import com.highlight.post.dto.*;
import com.highlight.post.dto.LikeRequest;
import com.highlight.post.entity.request.*;
import com.highlight.post.entity.request.CreateReelsDto;
import com.highlight.post.entity.response.CommonResponse;
import com.highlight.post.service.ReelService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;
import java.security.Principal;

import static com.highlight.post.util.DefaultCommonResponse.errorOccurredMsg;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("${reels.header}")
public class ReelsController {

    private final ReelService reelService;

    private static final String TOKEN_ERROR_MESSAGE = "Token should not be empty";

    private Mono<CommonResponse> handleError(Throwable e) {
        CommonResponse commonResponse = new CommonResponse();
        return errorOccurredMsg(commonResponse, "Error occurred while updating the post", e.getMessage());
    }

    private Mono<CommonResponse> handleTokenError() {
        CommonResponse commonResponse = new CommonResponse();
        return errorOccurredMsg(commonResponse, "Token is not recognized", TOKEN_ERROR_MESSAGE);
    }

    private boolean isPrincipalInvalid(Principal principal) {
        return principal == null || principal.getName().isEmpty();
    }


    @TrackExecutionTime
    @PatchMapping("${reels.method.update.likes}")
    public Mono<CommonResponse> likeReels(@RequestBody LikeRequestDto likeRequest,
                                          @CurrentUser Principal principal,
                                          @RequestHeader("Authorization") String token) {
        likeRequest.setUserName(principal.getName());
        return reelService.likeReels(likeRequest, principal, token);
    }

    @TrackExecutionTime
    @PatchMapping("${reels.method.update.action}")
    public Mono<CommonResponse> actionReels(@RequestBody ActionRequestDto actionRequestDto,
                                            @CurrentUser Principal principal) {
        actionRequestDto.setAuthUserId(principal.getName());
        return reelService.actionReels(actionRequestDto);
    }

    @TrackExecutionTime
    @PatchMapping("${reels.method.update.share}")
    public Mono<CommonResponse> shareReels(@RequestBody ShareRequestDto shareRequestDto,
                                           @CurrentUser Principal principal,
                                           @RequestHeader("Authorization") String token) {
        shareRequestDto.setAuthUserId(principal.getName());
        shareRequestDto.setToken(token);
        return reelService.shareReels(shareRequestDto, principal, token);
    }

    @TrackExecutionTime
    @PostMapping("${reels.method.get.all}")
    public Mono<CommonResponse> getReels(@RequestBody PaginationDto paginationDto,
                                         @CurrentUser Principal principal,
                                         @RequestHeader("Authorization") String token) {
        Pageable pageable = PageRequest.of((int)paginationDto.getPageNumber(), (int)paginationDto.getPageSize());
        return reelService.getReels(pageable, principal, token);
    }

    @TrackExecutionTime
    @PostMapping("${reels.method.get.reel}")
    public Mono<CommonResponse> getReels(@RequestBody HighlightsDto highlightsDto,
                                         @CurrentUser Principal principal,
                                         @RequestHeader("Authorization") String token) {
        return reelService.getIdReel(highlightsDto, principal, token);
    }

    @TrackExecutionTime
    @PostMapping("${reels.method.get.get-reels}")
    public Mono<PostResponse> findAllReels(@RequestBody PaginationDto paginationDto, @RequestHeader("Authorization")String token){
        Pageable pageable = PageRequest.of((int)paginationDto.getPageNumber(), (int)paginationDto.getPageSize());
        return reelService.findAllReels(pageable, token)
                .onErrorResume(Mono::error);
    }

    @TrackExecutionTime
    @GetMapping("${reels.method.get.personal}")
    public Mono<CommonResponse> getPersonalReels(@CurrentUser Principal principal,
                                                 @RequestHeader("Authorization") String token) {
        return reelService.getPersonalReels(principal, token);
    }

    @TrackExecutionTime
    @PostMapping("${reels.method.get.get-other-user}")
    public Mono<CommonResponse> getOtherUserReels(@RequestBody UserRequestDto userRequestDto,
                                                  @CurrentUser Principal principal,
                                                  @RequestHeader("Authorization") String token) {
        return reelService.getOtherUserReels(userRequestDto, principal, token);
    }

    @TrackExecutionTime
    @GetMapping("${reels.method.get.personal-for-profile}")
    public Mono<CommonResponse> getPersonalReelsForProfile(@CurrentUser Principal principal,
                                                           @RequestHeader("Authorization") String token) {
        return reelService.getPersonalReelsForProfile(principal, token);
    }

    @TrackExecutionTime
    @PostMapping("${reels.method.get.get-other-user-for-profile}")
    public Mono<CommonResponse> getOtherUserReelsForProfile(@RequestBody UserRequestDto userRequestDto,
                                                            @CurrentUser Principal principal,
                                                            @RequestHeader("Authorization") String token) {
        return reelService.getOtherUserReelsForProfile(userRequestDto, principal, token);
    }

    @TrackExecutionTime
    @DeleteMapping("${reels.method.delete}")
    public Mono<CommonResponse> deleteReels(@RequestBody DeleteRequestDto deleteRequestDto,
                                            @CurrentUser Principal principal,
                                            @RequestHeader("Authorization") String token) {
        return reelService.deleteReels(deleteRequestDto, principal, token);
    }

    @TrackExecutionTime
    @PostMapping("${reels.method.add.create-reels}")
    public Mono<CommonResponse> saveReels(@RequestBody CreateReelsDto createReelsDto,
                                          @CurrentUser Principal principal,
                                          @RequestHeader("Authorization") String token) {
        createReelsDto.setUserName(principal.getName());
        return reelService.saveReels(createReelsDto, principal, token, false);
    }

    @TrackExecutionTime
    @PostMapping("${reels.method.get.like}")
    public Mono<CommonResponse> getLikes(@CurrentUser Principal principal,
                                         @RequestBody LikeRequest likeRequest) {
        Pageable pageable = PageRequest.of((int)likeRequest.getPageNumber(), (int)likeRequest.getPageSize());
        return reelService.getLikes(likeRequest.getId(), principal, pageable);
    }

    @TrackExecutionTime
    @PostMapping("${reels.method.get.action}")
    public Mono<CommonResponse> getActions(@CurrentUser Principal principal,
                                           @RequestBody GetActionRequestDto getActionRequestDto) {
        getActionRequestDto.setUserName(principal.getName());
        Pageable pageable = PageRequest.of((int)getActionRequestDto.getPageNumber(), (int)getActionRequestDto.getPageSize());
        return reelService.getActions(getActionRequestDto, principal, pageable);
    }

    @TrackExecutionTime
    @PostMapping("${reels.method.get.share}")
    public Mono<CommonResponse> getShare(@CurrentUser Principal principal,
                                         @RequestBody LikeRequest likeRequest) {
        Pageable pageable = PageRequest.of((int)likeRequest.getPageNumber(), (int)likeRequest.getPageSize());
        return reelService.getShare(likeRequest.getId(), principal, pageable);
    }

    @TrackExecutionTime
    @PatchMapping("${reels.method.update.isPin}")
    public Mono<CommonResponse> updateIsPin(@RequestBody IsPinRequest isPinRequest,
                                            @CurrentUser Principal principal) {
        return reelService.updateIsPin(isPinRequest, principal);
    }

    @TrackExecutionTime
    @PostMapping("${reels.method.update.reels}")
    Mono<CommonResponse> updateReels(@RequestBody UpdateReelsDto updateReelsDto, @CurrentUser Principal principal, @RequestHeader("Authorization") String token){
        if (isPrincipalInvalid(principal)) {
            return handleTokenError();
        }
        log.info("LOG :: Update API called : {}",principal.getName());
        return reelService.updateReels(updateReelsDto,principal,token)
                .onErrorResume(this::handleError);

    }
}