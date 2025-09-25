package com.highlight.post.service;

import com.highlight.post.dto.CommentsCountDto;
import com.highlight.post.entity.request.comments.*;
import com.highlight.post.entity.response.CommonResponse;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.security.Principal;
import java.util.Map;

@Service
public interface CommentService {

    Mono<CommonResponse> addComment(CommentRequestDto commentRequestDto,Principal principal);

    Mono<Map<Long, Integer>> getCommentsCount(CommentsCountDto commentsCountDto, String authUserId);

    Mono<CommonResponse> updateCommentReels(UpdateCommentRequest updateCommentRequest,Principal principal);

    Mono<CommonResponse> updateActions(UpdateActionRequest updateActionRequest, Principal principal);

    Mono<CommonResponse> updateLikes(LikeRequest likeRequest,Principal principal);

    Mono<CommonResponse> deleteComment(DeleteRequest deleteRequest);

    Mono<CommonResponse> getParentComment(GetCommentRequest getCommentRequest, Pageable pageable, Principal principal, String token);

    Mono<CommonResponse> getChildComment(GetChildCommentRequest getChildCommentRequest, Principal principal, String token);
}
