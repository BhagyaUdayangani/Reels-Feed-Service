package com.highlight.post.service.impl;

import com.highlight.post.annotation.TrackExecutionTime;
import com.highlight.post.dto.UserPayload;
import com.highlight.post.entity.response.CommonUserResponse;
import com.highlight.post.entity.score_data.Impression;
import com.highlight.post.entity.score_data.LikeWeight;
import com.highlight.post.entity.score_data.ReelScore;
import com.highlight.post.entity.score_data.ShareWeight;
import com.highlight.post.exceptions.DataIngestionException;
import com.highlight.post.exceptions.InternalServerError;
import com.highlight.post.repository.ImpressionRepository;
import com.highlight.post.repository.LikeWeightRepository;
import com.highlight.post.repository.ReelScoreRepository;
import com.highlight.post.repository.ShareWeightRepository;
import com.highlight.post.service.ReelService;
import com.highlight.post.service.SequenceGeneratorService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.highlight.post.util.DateTimeUtility.getCurrentTimeInSec;

@Slf4j
@Service
public class ReelAnalyticsService {

    private final LikeWeightRepository likeWeightRepository;
    private final ShareWeightRepository shareWeightRepository;
    private final ImpressionRepository impressionRepository;
    private final ReelScoreRepository reelScoreRepository;
    private final WebClient webClient;
    private final ReelService reelService;
    private final SequenceGeneratorService sequenceGeneratorService;

    @Value("${user.service.method}")
    private String userUrl;

    public ReelAnalyticsService(LikeWeightRepository likeWeightRepository, ShareWeightRepository shareWeightRepository,
                                ImpressionRepository impressionRepository, ReelScoreRepository reelScoreRepository,
                                WebClient webClient, ReelService reelService, SequenceGeneratorService sequenceGeneratorService) {
        this.likeWeightRepository = likeWeightRepository;
        this.shareWeightRepository = shareWeightRepository;
        this.impressionRepository = impressionRepository;
        this.reelScoreRepository = reelScoreRepository;
        this.webClient = webClient;
        this.reelService = reelService;
        this.sequenceGeneratorService = sequenceGeneratorService;
    }

    @TrackExecutionTime
    @Transactional
    public Mono<Void> calculateAndStoreScores(Double scoreGreaterThan) {
        log.info("LOG:: Executing calculateAndStoreScores according to cron schedule");

        return Mono.zip(
                        collectLikeWeights(),
                        collectShareWeights(),
                        collectImpressions()
                ).flatMap(tuple -> {
                    Map<Long, Double> likeWeights = tuple.getT1();
                    Map<Long, Double> shareWeights = tuple.getT2();
                    Map<Long, Integer> impressions = tuple.getT3();
                    log.info("LOG:: impressions: {}", impressions);
                    log.info("LOG:: likeWeights: {}", likeWeights);
                    log.info("LOG:: shareWeights: {}", shareWeights);

                    Set<Long> imageIdsToProcess = impressions.keySet();
                    log.info("LOG:: imageIdsToProcess: {}", imageIdsToProcess);

                    if (!imageIdsToProcess.isEmpty()) {
                        return reelService.getReelsByIds(imageIdsToProcess)
                                .defaultIfEmpty(Collections.emptyMap()) // Provide a default empty map if no posts are found
                                .flatMap(postsByIds -> {
                                    if (postsByIds == null || postsByIds.isEmpty()) {
                                        log.warn("LOG:: No images found for IDs: {}", imageIdsToProcess);
                                        return Mono.empty(); // Return an empty Mono if there are no posts
                                    }
                                    log.info("LOG:: postsByIds: {}", postsByIds);
                                    Set<String> postDtoList = new HashSet<>(postsByIds.values());
                                    log.info("LOG:: postDtoList: {}", postDtoList);
                                    return getUsersByIds(postDtoList)
                                            .defaultIfEmpty(Collections.emptyMap()) // Provide a default empty map for user payloads
                                            .flatMap(userPayloadMap -> {
                                                log.info("LOG:: userPayloadMap: {}", userPayloadMap);
                                                if (userPayloadMap == null || userPayloadMap.isEmpty()) {
                                                    log.warn("LOG:: No user data found for posts: {}", postsByIds.keySet());
                                                    return Mono.empty(); // Return an empty Mono if user payloads are missing
                                                }
                                                return getImageScores()
                                                        .flatMap(existingPostScoreMap -> {
                                                            if (existingPostScoreMap == null || existingPostScoreMap.isEmpty()) {
                                                                log.warn("LOG:: No scores found for images: {}", imageIdsToProcess);
                                                            }
                                                            log.info("LOG:: existingPostScoreMap: {}", existingPostScoreMap);
                                                            return processScores(
                                                                    impressions,
                                                                    postsByIds,
                                                                    likeWeights,
                                                                    shareWeights,
                                                                    userPayloadMap,
                                                                    existingPostScoreMap != null ? existingPostScoreMap : Collections.emptyMap(),
                                                                    scoreGreaterThan
                                                            );
                                                        });
                                            });
                                })
                                .onErrorResume(e -> {
                                    log.error("LOG:: Error occurred while processing images: {}", e.getMessage(), e);
                                    return Mono.error(new DataIngestionException("Error processing images", e));
                                });
                    } else {
                        return Mono.error(new DataIngestionException("Error processing images, No images id in the DB"));
                    }
                })
                .doOnError(e -> log.error("LOG:: Error occurred while calculating and storing scores: {}", e.getMessage(), e))
                .then();
    }

    private Mono<Map<Long, ReelScore>> getImageScores() {
        return Mono.fromCallable(() -> reelScoreRepository.findAll().stream()
                        .collect(Collectors.toMap(
                                ReelScore::getPostId,
                                Function.identity()
                        )))
                .subscribeOn(Schedulers.boundedElastic())
                .doOnError(e -> log.error("LOG:: Error fetching image scores: {}", e.getMessage(), e));
    }

    private Mono<Void> processScores(Map<Long, Integer> impressions, Map<Long, String> postsByIds,
                                     Map<Long, Double> likeWeights, Map<Long, Double> shareWeights,
                                     Map<String, UserPayload> userPayloadMap, Map<Long, ReelScore> existingPostScoreMap,
                                     Double scoreGreaterThan) {
        List<ReelScore> scoresToSave = new ArrayList<>();

        impressions.forEach((imageId, impression) -> {
            try {
                String userId = postsByIds.get(imageId);
                if (userId != null) {
                    Double likeScore = likeWeights.getOrDefault(imageId, 0.0);
                    Double shareScore = shareWeights.getOrDefault(imageId, 0.0);
                    Double totalScore = calculateTotalScore(likeScore, shareScore, impression);

                    if (totalScore >= scoreGreaterThan) {
                        UserPayload userPayload = userPayloadMap.get(userId);
                        ReelScore existingPostScore = existingPostScoreMap.get(imageId);
                        log.info("LOG:: image id: {}, image score: {}", imageId, totalScore);
                        log.info("LOG:: existingPostScore: {}, image id: {}", existingPostScore, imageId);

                        if (existingPostScore != null) {
                            if(existingPostScore.getSecondSport() == null){
                                existingPostScore.setSecondSport(userPayload.getSecondarySport());
                            }
                            existingPostScore.setTotalScore(totalScore);
                            existingPostScore.setUpdatedAt(existingPostScore.getTotalScore().equals(totalScore)
                                    ? existingPostScore.getUpdatedAt() : getCurrentTimeInSec());
                        } else {
                            if (userPayload != null) {
                                existingPostScore = ReelScore.builder()
                                        .id(sequenceGeneratorService.getNextSequence("reels_score_sequence"))
                                        .postId(imageId)
                                        .userId(userId)
                                        .sport(userPayload.getSport())
                                        .country(userPayload.getCountry())
                                        .secondSport(userPayload.getSecondarySport())
                                        .totalScore(totalScore)
                                        .createdAt(getCurrentTimeInSec())
                                        .updatedAt(getCurrentTimeInSec())
                                        .build();
                            }
                        }

                        if (existingPostScore != null) {
                            scoresToSave.add(existingPostScore);
                        }
                    }
                }
            } catch (Exception e) {
                log.error("LOG:: Error processing score for imageId {}: {}", imageId, e.getMessage(), e);
                throw new DataIngestionException("Error processing image scores", e);
            }
        });

        if (!scoresToSave.isEmpty()) {
            log.info("LOG:: Saving image scores: {}", scoresToSave);
            return Flux.fromIterable(reelScoreRepository.saveAll(scoresToSave))
                    .doOnComplete(() -> log.info("LOG:: Saved all new image scores"))
                    .doOnError(e -> log.error("LOG:: Error saving image scores: {}", e.getMessage(), e))
                    .then();
        } else {
            return Mono.empty();
        }
    }

    private Mono<HashMap<Long, Double>> collectLikeWeights() {
        return Mono.fromCallable(() -> likeWeightRepository.findByStatus(true))
                .subscribeOn(Schedulers.boundedElastic())
                .flatMapMany(Flux::fromIterable)
                .collect(Collectors.toMap(
                        likeWeight -> likeWeight.getId().getReelId(),
                        LikeWeight::getScore,
                        Double::sum,
                        HashMap::new
                ))
                .doOnError(e -> log.error("LOG:: Error collecting like weights: {}", e.getMessage(), e))
                .onErrorResume(e -> Mono.error(new InternalServerError("Error collecting like weights", e)));
    }

    private Mono<HashMap<Long, Double>> collectShareWeights() {
        return Mono.fromCallable(() -> shareWeightRepository.findByStatus(true))
                .subscribeOn(Schedulers.boundedElastic())
                .flatMapMany(Flux::fromIterable)
                .collect(Collectors.toMap(
                        shareWeight -> shareWeight.getId().getReelId(),
                        ShareWeight::getScore,
                        Double::sum,
                        HashMap::new
                ))
                .doOnError(e -> log.error("LOG:: Error collecting share weights: {}", e.getMessage(), e))
                .onErrorResume(e -> Mono.error(new DataIngestionException("Error collecting share weights", e)));
    }

    private Mono<HashMap<Long, Integer>> collectImpressions() {
        return Mono.fromCallable(() -> impressionRepository.findByStatus(true))
                .subscribeOn(Schedulers.boundedElastic())
                .flatMapMany(Flux::fromIterable)
                .collect(Collectors.toMap(
                        Impression::getReelId,
                        Impression::getImpressions,
                        Integer::sum,
                        HashMap::new
                ))
                .doOnError(e -> log.error("LOG:: Error collecting impressions: {}", e.getMessage(), e))
                .onErrorResume(e -> Mono.error(new DataIngestionException("Error collecting impressions", e)));
    }

    public Mono<Map<String, UserPayload>> getUsersByIds(Set<String> userIds) {
        log.info("LOG:: Fetching users by IDs, count: {}", userIds.size());

        if (userIds.isEmpty()) {
            return Mono.error(new IllegalArgumentException("User IDs list is empty"));
        }

        return webClient.post()
                .uri(userUrl)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(userIds) // Use bodyValue for simpler payload insertion
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<CommonUserResponse<List<UserPayload>>>() {})
                .flatMap(commonResponse -> {
                    if (commonResponse.getData() == null || commonResponse.getData().isEmpty()) {
                        return Mono.error(new IllegalArgumentException("User data list is empty"));
                    }
                    // Create a map from the user data
                    return Mono.just(commonResponse.getData()
                            .stream()
                            .collect(Collectors.toMap(UserPayload::getUserName, userPayload -> userPayload)));
                })
                .doOnSuccess(map -> log.info("LOG:: Successfully fetched {} users", map.size()))
                .onErrorMap(e -> {
                    log.error("LOG:: Unexpected error fetching users by IDs: {}", userIds, e);
                    return new DataIngestionException("Unexpected error fetching users by IDs", e);
                });
    }

    private Double calculateTotalScore(Double likeWeight, Double shareWeight, Integer impression) {
        if (impression == null || impression == 0) {
            throw new IllegalArgumentException("Impression must be a positive integer");
        }

        double score = (likeWeight + shareWeight);

        if (impression >= 101 && impression <= 500) {
            score += (impression * 6.0 / 100.0);
        } else if (impression >= 501 && impression <= 1000) {
            score += (impression * 8.0 / 100.0);
        } else if (impression >= 1001 && impression <= 5000) {
            score += (impression * 10.0 / 100.0);
        } else if (impression >= 5001) {
            score += (impression * 12.0 / 100.0);
        }

        return score;
    }
}