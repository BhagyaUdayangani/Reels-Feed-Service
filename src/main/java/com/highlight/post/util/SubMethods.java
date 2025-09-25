package com.highlight.post.util;

import com.highlight.post.dto.HighlightsDto;
import com.highlight.post.entity.Highlights;
import com.highlight.post.entity.cascaded_tables.Like;
import com.highlight.post.entity.cascaded_tables.Share;
import com.highlight.post.enums.ContentType;
import com.highlight.post.repository.CommentRepository;
import com.highlight.post.repository.ReelsRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import java.util.ArrayList;
import java.util.List;


@Slf4j
@Component
@RequiredArgsConstructor
public class SubMethods {

    private final CommentRepository commentRepository;

    private final ReelsRepository reelsRepository;

    public Long getReelsTotalCount(){
        return reelsRepository.count();
    }


    public Mono<List<HighlightsDto>> convertReelsToDto(List<Highlights> highlightsList) {

        if (highlightsList.isEmpty()) {
            return Mono.just(new ArrayList<>());
        }

        List<HighlightsDto> result = new ArrayList<>();

        for (Highlights highlights : highlightsList) {

            long commentCountForPost = getCommentCountForPost(highlights.getId());

            long likesCount = getCountLikesForCurrentReels(highlights);

            long shareCount = getCountShareForCurrentReels(highlights);

            HighlightsDto highlightsDto = createHighlightsDto(highlights, likesCount, shareCount, commentCountForPost);

            result.add(highlightsDto);

        }

        return Mono.just(result);
    }

    private long getCountShareForCurrentReels(Highlights highlights) {
        return highlights.getShare()
                .stream()
                .filter(Share::getStatus)
                .count();
    }

    private long getCountLikesForCurrentReels(Highlights highlights) {
        return highlights.getLikes()
                .stream()
                .filter(Like::getStatus)
                .count();
    }

    private Long getCommentCountForPost(Long postId) {
        log.info("LOG :: getCommentCountForPost postId: {}", postId);

        Long commentCount = commentRepository.countByPostIdAndStatusTrue(postId);
        log.info("LOG :: commentCount : {}", commentCount);
        return commentCount != null ? commentCount : 0L;
    }


    public HighlightsDto createHighlightsDto(Highlights highlights, long likeCount, long shareCount, long commentCount) {
        return HighlightsDto
                .builder()
                .id(highlights.getId())
                .authUserId(highlights.getAuthUserId())
                .referenceId(highlights.getReferencePost() == null ? 0 : highlights.getReferencePost().getId())
                .referencePost(highlights.getReferencePost())
                .caption(highlights.getCaption())
                .createdAt(highlights.getCreatedAt())
                .status(!highlights.getFlagged() && highlights.getStatus())
                .videoUrl(highlights.getVideoUrl())
                .thumbnailUrl(highlights.getThumbnailUrl())
                .likesCount(likeCount)
                .contentType(ContentType.REELS)
                .shareCount(shareCount)
                .commentsCount(commentCount)
                .isPin(highlights.getIsPin())
                .updatedAt(highlights.getUpdatedAt())
                .build();
    }

}