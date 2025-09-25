package com.highlight.post.service.impl;

import com.highlight.post.annotation.TrackExecutionTime;
import com.highlight.post.enums.ActionType;
import com.highlight.post.repository.*;
import com.highlight.post.service.ReportedReelsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReportedReelsServiceImpl implements ReportedReelsService {

    private final ActionRepository actionRepository;

    @TrackExecutionTime
    @Override
    public Mono<Map<String, Long>> getReportCountsForReels(List<String> authUserIds) {
        return Mono.fromCallable(() -> actionRepository.countHighlightsByAuthUserId(ActionType.REPORT))
                .flatMap(objects -> {
                    Map<String, Long> map = new HashMap<>();
                    if (objects != null && !objects.isEmpty()) {
                        objects.forEach(highlight -> map.put((String) highlight[0], (Long) highlight[1]));
                    }
                    return Mono.just(map);
                })
                .onErrorResume(e -> {
                    log.error(e.getMessage());
                    return Mono.error(e);
                })
                .subscribeOn(Schedulers.boundedElastic());
    }

}
