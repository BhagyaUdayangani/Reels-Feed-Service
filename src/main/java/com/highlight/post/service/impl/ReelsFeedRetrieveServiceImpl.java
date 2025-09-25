package com.highlight.post.service.impl;

import com.highlight.post.annotation.TrackExecutionTime;
import com.highlight.post.dto.CommentsCountDto;
import com.highlight.post.dto.HighlightModel;
import com.highlight.post.entity.cascaded_tables.Like;
import com.highlight.post.entity.cascaded_tables.Share;
import com.highlight.post.entity.Highlights;
import com.highlight.post.entity.request.ReelRequest;
import com.highlight.post.entity.request.ReelStatusRequest;
import com.highlight.post.entity.score_data.ReelScore;
import com.highlight.post.enums.LikeType;
import com.highlight.post.enums.UserRole;
import com.highlight.post.enums.Sport;
import com.highlight.post.exceptions.InvalidPostRequestException;
import com.highlight.post.repository.ActionRepository;
import com.highlight.post.repository.ReelScoreRepository;
import com.highlight.post.repository.ReelsRepository;
import com.highlight.post.service.CommentService;
import com.highlight.post.service.ReelFeedService;
import com.highlight.post.service.ReelsFeedRetrieveService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@AllArgsConstructor
public class ReelsFeedRetrieveServiceImpl implements ReelsFeedRetrieveService {

    private final ReelsRepository reelsRepository;
    private final ActionRepository actionRepository;
    private final ReelFeedService reelFeedService;
    private final CommentService commentService;

    private static final double SAME_SPORT_RATIO = 0.6;
    private final ReelScoreRepository imageScoreRepository;

    public Flux<ReelScore> getAllImageScores() {
        List<ReelScore> all = imageScoreRepository.findAll();
        if (!all.isEmpty()) {
            all.sort(Comparator.comparing(ReelScore::getTotalScore).reversed());
            return Flux.fromIterable(all);
        }
        return Flux.fromIterable(new ArrayList<>());
    }

    @TrackExecutionTime
    @Override
    public Mono<List<Long>> getReelIdsByUserDetails(ReelRequest imageRequest) {
        log.info("LOG:: getImageIdsByUserDetails {} ", imageRequest);

        if (imageRequest.getPostCount() <= 0) {
            return Mono.error(new InvalidPostRequestException("Images count must be greater than zero"));
        }

        return getAllImageScores().collectList()
                .flatMap(allPostScores -> {
                    if (allPostScores.isEmpty()) {
                        return Mono.just(new ArrayList<Long>());
                    }

                    return Mono.zip(
                            filterPostScoresNotFollow(allPostScores, imageRequest.getPrimarySport()),
                            filterPostScores(allPostScores, imageRequest.getSecondarySport()),
                            filterPostScores(allPostScores, imageRequest.getPrimarySport(), imageRequest.getSecondarySport())
                    ).flatMap(tuple -> {
                        List<ReelScore> sameSportPosts = tuple.getT1();
                        List<ReelScore> secondSportPosts = tuple.getT2();
                        List<ReelScore> otherSportPosts = tuple.getT3();

                        int postCount = imageRequest.getPostCount();
                        int sameSportCount = (int) (postCount * SAME_SPORT_RATIO);

                        Set<Long> postIds = new HashSet<>(extractPostIds(sameSportPosts, sameSportCount));
                        int remainingCount = postCount - postIds.size();

                        if (imageRequest.getRole().equals(UserRole.ROLE_FAN)) {
                            postIds.addAll(extractPostIds(secondSportPosts, remainingCount));
                        } else {
                            postIds.addAll(extractPostIds(otherSportPosts, remainingCount));
                        }

                        if (postCount > postIds.size()) {
                            postIds.addAll(extractPostIds(otherSportPosts, postCount - postIds.size()));
                        }

                        List<Long> ids = new ArrayList<>(postIds);
                        return Mono.just(ids);
                    });
                }).onErrorResume(e -> {
                    log.error("LOG:: Error in getImageIdsByUserDetails: ", e);
                    return Mono.error(e);
                });
    }

    private Mono<List<ReelScore>> filterPostScoresNotFollow(List<ReelScore> allPostScores, Sport sport) {
        return Flux.fromIterable(allPostScores)
                .filter(postScore -> sport.equals(postScore.getSport()))
                .collectList();
    }

    private Mono<List<ReelScore>> filterPostScores(List<ReelScore> allPostScores, Set<Sport> sport) {
        return Flux.fromIterable(allPostScores)
                .filter(postScore -> postScore.getSecondSport() != null
                        && postScore.getSecondSport().stream().anyMatch(sport::contains))
                .collectList();
    }

    private Mono<List<ReelScore>> filterPostScores(List<ReelScore> allPostScores, Sport primarySport, Set<Sport> secondarySport) {
        return Flux.fromIterable(allPostScores)
                .filter(postScore -> !primarySport.equals(postScore.getSport())
                        && (postScore.getSecondSport() == null || postScore.getSecondSport().stream().noneMatch(secondarySport::contains)))
                .collectList();
    }

    private Set<Long> extractPostIds(List<ReelScore> postScores, int count) {
        return postScores.stream()
                .limit(count)
                .map(ReelScore::getPostId)
                .collect(Collectors.toSet());
    }

    @Override
    public Mono<List<Highlights>> checkReelsDeleteStatus(List<Long> imageIds) {
        log.info("LOG:: Checking images delete status by IDs: {}", imageIds);
        return Mono.fromCallable(() -> reelsRepository.findByIdInAndStatusTrueAndFlaggedFalse(imageIds))
                .subscribeOn(Schedulers.boundedElastic());
    }

    @TrackExecutionTime
    @Transactional
    @Override
    public Mono<List<HighlightModel>> checkReelsStatus(ReelStatusRequest imageStatusRequest) {
        log.info("LOG:: Checking images availability by IDs: {}", imageStatusRequest);

        return checkReelsDeleteStatus(imageStatusRequest.getReelIds())
                .flatMap(polls -> checkActionAndFilterPoll(imageStatusRequest, polls))
                .flatMap(filteredPolls -> {
                    // Fetch comments count
                    List<Long> pollIds = filteredPolls.stream().map(Highlights::getId).collect(Collectors.toList());
                    CommentsCountDto commentsCountDto = CommentsCountDto.builder().ids(pollIds).build();

                    return commentService.getCommentsCount(commentsCountDto, imageStatusRequest.getAuthUserId())
                            .map(commentCounts -> enrichPollsWithComments(filteredPolls, commentCounts, imageStatusRequest.getAuthUserId()))
                            .doOnSuccess(predictionModels ->
                                // Background process for impressions
                                Mono.fromRunnable(() ->
                                        consumeImpressionRequests(
                                                filteredPolls.stream().map(Highlights::getId).collect(Collectors.toSet()),
                                                imageStatusRequest.getAuthUserId()
                                        )
                                ).subscribeOn(Schedulers.boundedElastic()).subscribe(
                                        null, // onSuccess, no action required.
                                        throwable -> log.warn("LOG:: Failed to process impression requests: {}", throwable.getMessage())
                                )
                            );
                })
                .onErrorResume(e -> {
                    log.error("LOG:: Error processing poll status request: {}", e.getMessage(), e);
                    return handlePollStatusRequestError(imageStatusRequest, e);
                });
    }

    private List<HighlightModel> enrichPollsWithComments(List<Highlights> highlights, Map<Long, Integer> commentCounts, String authUserId) {
        log.info("LOG:: Fetching reference post for poll IDs size: {}", highlights.size());

        return highlights.stream()
                .map(poll -> {

                    Set<Like> likes = poll.getLikes().stream().filter(Like::getStatus).collect(Collectors.toSet());
                    Set<Share> shares = poll.getShare().stream().filter(Share::getStatus).collect(Collectors.toSet());

                    return HighlightModel.builder()
                            .id(poll.getId())
                            .authUserId(poll.getAuthUserId())
                            .caption(poll.getCaption())
                            .videoUrl(poll.getVideoUrl())
                            .thumbnailUrl(poll.getThumbnailUrl())
                            .referencePost(poll.getReferencePost())
                            .likeTypes(getUserLikeTypes(poll, authUserId))
                            .likes(likes)
                            .share(shares)
                            .actions(poll.getActions())
                            .likesCount(likes.size())
                            .shareCount(shares.size())
                            .commentsCount(commentCounts.getOrDefault(poll.getId(), 0))
                            .status(!poll.getFlagged() && poll.getStatus())
                            .isPin(poll.getIsPin())
                            .createdAt(poll.getCreatedAt())
                            .updatedAt(poll.getUpdatedAt())
                            .build();
                })
                .sorted(Comparator.comparingLong(HighlightModel::getCreatedAt).reversed())
                .toList();
    }

    private List<LikeType> getUserLikeTypes(Highlights poll, String authUserId) {
        return poll.getLikes().stream()
                .filter(like -> like.getUserName().equals(authUserId))
                .map(Like::getLikeTypes)
                .findFirst()
                .orElse(Collections.emptyList());
    }

    private Mono<List<Highlights>> checkActionAndFilterPoll(ReelStatusRequest imageStatusRequest, List<Highlights> polls) {
        List<Long> pollIds = polls.stream().map(Highlights::getId).toList();

        return Mono.fromCallable(() -> actionRepository.findHiddenActionsByHighlightsIdsAndUserName(
                        pollIds,
                        imageStatusRequest.getAuthUserId()
                ))
                .subscribeOn(Schedulers.boundedElastic())
                .map(hiddenActions -> {
                    // Get IDs of polls that have "HIDE" actions
                    Set<Long> hiddenPollIds = hiddenActions.stream()
                            .map(action -> action.getHighlights().getId())
                            .collect(Collectors.toSet());

                    // Filter out hidden polls from the original list
                    return polls.stream()
                            .filter(prediction -> !hiddenPollIds.contains(prediction.getId()))
                            .toList();
                })
                .onErrorResume(e -> {
                    log.error("LOG:: Error checking actions for poll IDs {}: ", pollIds, e);
                    return Mono.just(Collections.emptyList());
                });
    }

    private Mono<List<HighlightModel>> handlePollStatusRequestError(ReelStatusRequest imageStatusRequest, Throwable e) {
        log.error("LOG:: Error checking poll delete status for request {}: {}", imageStatusRequest, e.getMessage());
        return Mono.just(Collections.emptyList());
    }

    public void consumeImpressionRequests(Set<Long> impressionPayloads, String authUserId) {
        log.info("LOG:: Consumed Impression Requests: {}", impressionPayloads);
        reelFeedService.processImpressionMessage(impressionPayloads, authUserId);
    }

    @TrackExecutionTime
    @Override
    public Mono<List<ReelScore>> getAllReels() {
        return Mono.just(imageScoreRepository.findAll());
    }
}
