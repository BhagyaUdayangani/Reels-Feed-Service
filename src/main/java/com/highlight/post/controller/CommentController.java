package com.highlight.post.controller;

import com.highlight.post.annotation.CurrentUser;
import com.highlight.post.annotation.TrackExecutionTime;
import com.highlight.post.entity.request.comments.*;
import com.highlight.post.entity.response.CommonResponse;
import com.highlight.post.service.CommentService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;
import java.security.Principal;

@RestController
@RequiredArgsConstructor
@RequestMapping("${comments.header}")
public class CommentController {

    private final CommentService commentService;

    @TrackExecutionTime
    @PostMapping("${comments.method.get.parent-comment}")
    public Mono<CommonResponse> getParentReels(@RequestBody GetCommentRequest getCommentRequest,
                                               @CurrentUser Principal principal,
                                               @RequestHeader("Authorization") String token) {
        Pageable pageable = PageRequest.of((int) getCommentRequest.getPageNumber(),
                (int) getCommentRequest.getPageSize(),
                Sort.by(Sort.Order.desc("createdAt")));
        return commentService.getParentComment(getCommentRequest, pageable, principal, token);
    }

    @TrackExecutionTime
    @PostMapping("${comments.method.get.child-comment}")
    public Mono<CommonResponse> getChildReels(@RequestBody GetChildCommentRequest getChildCommentRequest,
                                              @CurrentUser Principal principal,
                                              @RequestHeader("Authorization") String token) {
        getChildCommentRequest.setUserName(principal.getName());
        return commentService.getChildComment(getChildCommentRequest, principal, token);
    }

    @TrackExecutionTime
    @PostMapping("${comments.method.add}")
    public Mono<CommonResponse> commentReels(@RequestBody CommentRequestDto commentRequestDto,
                                             @CurrentUser Principal principal) {
        commentRequestDto.setUserName(principal.getName());
        return commentService.addComment(commentRequestDto, principal);
    }

    @TrackExecutionTime
    @PatchMapping("${comments.method.update.update-comment}")
    public Mono<CommonResponse> updateCommentReels(@RequestBody UpdateCommentRequest updateCommentRequest,
                                                   @CurrentUser Principal principal) {
        updateCommentRequest.setUserName(principal.getName());
        return commentService.updateCommentReels(updateCommentRequest, principal);
    }

    @TrackExecutionTime
    @PatchMapping("${comments.method.update.update-action}")
    public Mono<CommonResponse> updateActionReels(@RequestBody UpdateActionRequest updateActionRequest,
                                                  @CurrentUser Principal principal) {
        updateActionRequest.setUserName(principal.getName());
        return commentService.updateActions(updateActionRequest, principal);
    }

    @TrackExecutionTime
    @PatchMapping("${comments.method.update.update-like}")
    public Mono<CommonResponse> updateReelsLike(@RequestBody LikeRequest likeRequest,
                                                @CurrentUser Principal principal) {
        likeRequest.setUserName(principal.getName());
        return commentService.updateLikes(likeRequest, principal);
    }

    @TrackExecutionTime
    @DeleteMapping("${comments.method.delete}")
    public Mono<CommonResponse> deleteComments(@RequestBody DeleteRequest deleteRequest,
                                               @CurrentUser Principal principal) {
        deleteRequest.setUserName(principal.getName());
        return commentService.deleteComment(deleteRequest);
    }
}