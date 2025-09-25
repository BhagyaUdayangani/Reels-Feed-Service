package com.highlight.post.service.impl;

import com.highlight.post.annotation.TrackExecutionTime;
import com.highlight.post.entity.request.LikeRequest;
import com.highlight.post.entity.request.ShareRequestDto;
import com.highlight.post.entity.score_data.Impression;
import com.highlight.post.entity.score_data.LikeWeight;
import com.highlight.post.entity.score_data.ShareWeight;
import com.highlight.post.entity.score_data.WeightKey;
import com.highlight.post.enums.ProfileType;
import com.highlight.post.enums.UserRole;
import com.highlight.post.exceptions.ProcessingException;
import com.highlight.post.repository.ImpressionRepository;
import com.highlight.post.repository.LikeWeightRepository;
import com.highlight.post.repository.ShareWeightRepository;
import com.highlight.post.service.ReelFeedService;
import com.highlight.post.service.SequenceGeneratorService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static com.highlight.post.util.DateTimeUtility.getCurrentTimeInSec;
import static com.highlight.post.util.ReelWeightCalculator.calculateLikeWeight;
import static com.highlight.post.util.ReelWeightCalculator.calculateShareWeight;

@Slf4j
@Service
@AllArgsConstructor
public class ReelFeedServiceImpl implements ReelFeedService {

    private final ImpressionRepository impressionRepository;
    private final SequenceGeneratorService sequenceGeneratorService;
    private final ShareWeightRepository shareWeightRepository;
    private final LikeWeightRepository likeWeightRepository;

    @TrackExecutionTime
    @Override
    public void processImpressionMessage(Set<Long> reelIds, String authUserId) {
        log.info("LOG:: Processing Impression message: {}", reelIds);

        List<Impression> impressions = new ArrayList<>();

        reelIds.forEach(reelId -> impressions.add(Impression.builder()
                .id(sequenceGeneratorService.getNextSequence("impression_sequence"))
                .reelId(reelId)
                .impressions(1)
                .userName(authUserId)
                .createdAt(getCurrentTimeInSec())
                .updatedAt(getCurrentTimeInSec())
                .status(true)
                .build()));

        impressionRepository.saveAll(impressions);
        log.info("LOG:: Saved {} Impression size", impressions.size());
    }

    @TrackExecutionTime
    @Override
    public Mono<Void> processLikeWeight(LikeRequest likeRequest, String authUserId, UserRole userType) {
        log.info("LOG:: Inside the updateLikeWeight method");

        return Mono.fromRunnable(() -> deleteLikeWeightByReelIdAndUserId(likeRequest.getId(), authUserId))
                .subscribeOn(Schedulers.boundedElastic())
                .then(Mono.fromCallable(() -> {
                    double score = calculateLikeWeight(likeRequest.getLikes().size(), ProfileType.valueOf(userType.getValue()));
                    LikeWeight likeWeight = generateLikeWeightObj(likeRequest, score, authUserId);
                    saveLikeWeights(likeWeight);
                    return null;
                }).subscribeOn(Schedulers.boundedElastic()))
                .doOnError(e -> {
                    log.error("LOG:: Error processing like weight: {}", e.getMessage());
                    throw new ProcessingException("Error processing like weight: " + e.getMessage());
                }).then();
    }

    private LikeWeight generateLikeWeightObj(LikeRequest payload, double score, String authUserId) {
        WeightKey weightKey = WeightKey.builder()
                .reelId(payload.getId())
                .userName(authUserId)
                .build();

        return LikeWeight.builder()
                .id(weightKey)
                .status(true)
                .score(score)
                .createdAt(getCurrentTimeInSec())
                .updatedAt(getCurrentTimeInSec())
                .build();
    }

    public void deleteLikeWeightByReelIdAndUserId(Long reel, String authUserId) {
        try {
            WeightKey weightKey = WeightKey.builder()
                    .reelId(reel)
                    .userName(authUserId)
                    .build();
            likeWeightRepository.deleteById(weightKey);
        } catch (Exception e) {
            log.error("LOG:: Error deleting like weight by reelId and userId: {}", e.getMessage());
            throw new ProcessingException("Error deleting like weight by reelId and userId: " + e.getMessage());
        }
    }

    public void saveLikeWeights(LikeWeight likes) {
        try {
            likeWeightRepository.save(likes);
        } catch (Exception e) {
            log.error("LOG:: Error saving like weights: {}", e.getMessage());
            throw new ProcessingException("Error saving like weights: " + e.getMessage());
        }
    }

    @TrackExecutionTime
    @Override
    public Mono<Void> processShareWeight(ShareRequestDto shareRequest, String authUserId) {
        log.info("LOG:: Inside the NewsFeedServiceImpl updateShareWeight");
        long start = System.currentTimeMillis();

        double score = calculateShareWeight(1, ProfileType.valueOf(shareRequest.getUserType().getValue()));
        ShareWeight newShareWeight = generateShareWeight(shareRequest, score, authUserId);

        return fetchShareWeightAsync(shareRequest.getId(), authUserId)
                .defaultIfEmpty(newShareWeight)
                .flatMap(existingWeight -> {
                    if (!existingWeight.equals(newShareWeight)) {
                        newShareWeight.setId(existingWeight.getId());
                        double v = existingWeight.getStatus() ? existingWeight.getScore() : existingWeight.getScore() * -1;
                        newShareWeight.setScore(newShareWeight.getScore() + v);
                        newShareWeight.setCreatedAt(existingWeight.getCreatedAt());
                    }
                    return Mono.just(newShareWeight);
                })
                .flatMap(weight -> saveShareWeights(weight)
                        .doOnSuccess(savedShareWeight -> log.info("LOG:: Saved shareWeight: {}", savedShareWeight)))
                .doOnError(e -> log.error("LOG:: Error updating or saving share-weight: {}", e.getMessage()))
                .onErrorResume(e -> Mono.error(new ProcessingException("Error updating or saving share-weight: " + e.getMessage())))
                .doFinally(signalType -> {
                    long end = System.currentTimeMillis();
                    log.info("LOG:: time for Save shareWeights: {} ms", end - start);
                });
    }

    private ShareWeight generateShareWeight(ShareRequestDto shareRequest, double score, String authUserId) {
        WeightKey weightKey = WeightKey.builder()
                .reelId(shareRequest.getId())
                .userName(authUserId)
                .build();

        return ShareWeight.builder()
                .id(weightKey)
                .status(true)
                .score(score)
                .createdAt(getCurrentTimeInSec())
                .updatedAt(getCurrentTimeInSec())
                .build();
    }

    private Mono<ShareWeight> fetchShareWeightAsync(Long reelId, String username) {
        return Mono.fromCallable(() ->
                        shareWeightRepository.findById_ReelIdAndId_UserName(reelId, username).orElse(null))
                .subscribeOn(Schedulers.boundedElastic());
    }

    private Mono<Void> saveShareWeights(ShareWeight shareWeight) {
        return Mono.fromCallable(() ->
                shareWeightRepository.save(shareWeight)).then().subscribeOn(Schedulers.boundedElastic());
    }
}
