package com.highlight.post.service.impl;

import com.highlight.post.config.kafka.KafkaProducer;
import com.highlight.post.dto.AnalyticsDto;
import com.highlight.post.dto.AppealRequest;
import com.highlight.post.dto.PostCountResponse;
import com.highlight.post.dto.ReportActionDto;
import com.admin.service.dto.ReportDto;
import com.highlight.post.entity.Highlights;
import com.highlight.post.entity.cascaded_tables.Action;
import com.highlight.post.enums.ActionType;
import com.highlight.post.enums.ContentType;
import com.highlight.post.exceptions.RuntimeExceptions;
import com.highlight.post.repository.ReelsRepository;
import com.highlight.post.service.AdminService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.security.Principal;
import java.time.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static com.highlight.post.util.DateTimeUtility.getCurrentTimeInSec;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService {

    private final ReelsRepository reelsRepository;
    private final KafkaProducer kafkaProducer;

    @Value("${reels.size.for.premium.user}")
    private Integer premiumUserReelsSize;

    @Value("${reels.size.for.normal.user}")
    private Integer normalUserReelsSize;


    @Override
    public void createReportDtoForReels(Highlights highlights) {
        log.info("LOG :: createReportDtoForReels called for postId: {}", highlights.getId());
        List<Action> actions = highlights.getActions().stream()
                .filter(action -> action.getActionType().equals(ActionType.REPORT)
                        && action.getStatus()).toList();
        List<ReportActionDto> reportActionDtoList = new ArrayList<>();

        actions.forEach(action -> {
            ReportActionDto reportActionDto = ReportActionDto.builder()
                    .actionId(action.getId())
                    .reporter(action.getUserName())
                    .reason(action.getReportDescription())
                    .createdAt(action.getCreatedAt())
                    .updatedAt(action.getUpdatedAt())
                    .status(action.getStatus())
                    .build();
            reportActionDtoList.add(reportActionDto);
        });

        ReportDto reportDto = ReportDto.builder()
                .contentType(ContentType.REELS)
                .actionCount(actions.size())
                .authUserId(highlights.getAuthUserId())
                .flaggedAt(highlights.getFlagged() ? getCurrentTimeInSec() : null)
                .postId(highlights.getId())
                .reportActions(reportActionDtoList)
                .status(true)
                .flagged(highlights.getFlagged())
                .build();
        kafkaProducer.sendReport(reportDto);
    }

    @Override
    public long countReelsBetweenEpochs(long startEpoch, long endEpoch) {
        return reelsRepository.countByCreatedAtBetweenAndStatusEqualsAndReferencePostIsNullAndFlaggedFalse(startEpoch, endEpoch,true);
    }

    @Override
    public Mono<List<PostCountResponse>> getAnalyticsReelsCount(AnalyticsDto analyticsDto) {
        ZoneId zoneId = ZoneId.systemDefault();
        ZonedDateTime startOfMonth = LocalDate.now().withDayOfMonth(1).atStartOfDay(zoneId);
        long startTime = startOfMonth.toInstant().getEpochSecond();

        ZonedDateTime endOfMonth = LocalDate.now()
                .withDayOfMonth(LocalDate.now().lengthOfMonth())
                .atTime(23, 59, 59, 999_999_999)
                .atZone(zoneId);
        long endTime = endOfMonth.toInstant().getEpochSecond();

        log.info("LOG :: getAnalyticsReelsCount startTime : {}",startTime);
        log.info("LOG :: getAnalyticsReelsCount endTime : {}",endTime);

        return Flux.fromIterable(analyticsDto.getAuthUserIds())
                .flatMap(authUserId -> {

                    Mono<Long> monthlyCountMono = Mono.fromCallable(() ->
                            countByStatusTrueAndCreatedAtBetweenAndAuthUserId(startTime, endTime, authUserId)
                    ).subscribeOn(Schedulers.boundedElastic());

                    Mono<Long> totalCountMono = Mono.fromCallable(() ->
                            countByStatusTrueAndAuthUserId(authUserId)
                    ).subscribeOn(Schedulers.boundedElastic());

                    return Mono.zip(monthlyCountMono, totalCountMono)
                            .map(tuple -> PostCountResponse.builder()
                                    .authUserId(authUserId)
                                    .monthlyCount(tuple.getT1())
                                    .totalCount(tuple.getT2())
                                    .build());
                })
                .collectList()
                .onErrorResume(e -> {
                    log.error("LOG :: Error occurred while getAnalyticsReelsCount : ", e);
                    return Mono.just(Collections.emptyList());
                });
    }

    @Override
    public boolean isReelLimitReached(AppealRequest appealRequest, Principal principal) {
        try {
            long currentCount = reelsRepository.countByAuthUserIdAndReferenceReelIsNullAndStatus(
                appealRequest.getAuthUserId(), true);
            log.info("LOG :: Current reel count for user {}: {}", appealRequest.getAuthUserId(), currentCount);
            int maxSize = appealRequest.isPremium() ? premiumUserReelsSize : normalUserReelsSize;
            log.info("LOG :: Max reel size for user {}: {}", appealRequest.getAuthUserId(), maxSize);
            return currentCount >= maxSize;
        } catch (Exception e) {
            log.error("Error checking reel limit for user: {}", appealRequest.getAuthUserId(), e);
            // Decide on a default behavior, e.g., deny by default
            return false;
        }
    }

    @Override
    public  long countAllReels() {
        return reelsRepository.countByStatusEqualsAndReferencePostIsNullAndFlaggedFalse(true);
    }

    @Override
    public Mono<Highlights> getContentByPostId(Long postId) {
        return Mono.fromCallable(() -> reelsRepository.findById(postId))
                .subscribeOn(Schedulers.boundedElastic())
                .flatMap(optionalPost -> optionalPost
                        .map(Mono::just)
                        .orElseGet(() -> Mono.error(new RuntimeException("Reels not found"))));
    }

    private long countByStatusTrueAndCreatedAtBetweenAndAuthUserId(long startTime, long endTime, String authUserId){
        return reelsRepository.countByStatusTrueAndCreatedAtBetweenAndAuthUserIdAndFlaggedFalse(startTime, endTime, authUserId);
    }

    private long countByStatusTrueAndAuthUserId(String authUserId){
        return reelsRepository.countByStatusTrueAndAuthUserIdAndFlaggedFalse(authUserId);
    }



}
