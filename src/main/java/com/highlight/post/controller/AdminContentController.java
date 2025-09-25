package com.highlight.post.controller;

import com.highlight.post.annotation.CurrentUser;
import com.highlight.post.dto.AnalyticsDto;
import com.highlight.post.dto.AppealRequest;
import com.highlight.post.dto.PostCountResponse;
import com.highlight.post.service.AdminService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequiredArgsConstructor
@RequestMapping("${admin-content.header}")
public class AdminContentController {

    private final AdminService adminService;

    @PostMapping("${admin-content.method.content}")
    public Mono<Map<Long, String>> getContentsByPostIds(@RequestBody List<Long> postIds) {
        return Flux.fromIterable(postIds)
                .flatMap(postId -> adminService.getContentByPostId(postId)
                        .map(highlight -> Map.entry(postId, highlight.getVideoUrl())))
                .collectMap(Map.Entry::getKey, Map.Entry::getValue);
    }

    @PostMapping("${admin-content.method.reels-count}")
    public ResponseEntity<Map<String, Long>> getReelsCount(@RequestBody Map<String, Long> request) {
        long startEpoch = request.getOrDefault("startEpoch", 0L);
        long endEpoch = request.getOrDefault("endEpoch", 0L);

        long count;
        if (startEpoch == 0L && endEpoch == 0L) {
            // If both epochs are 0, count all reels
            count = adminService.countAllReels();
        } else {
            // Otherwise, the count reels between the specified epochs
            count = adminService.countReelsBetweenEpochs(startEpoch, endEpoch == 0L ? System.currentTimeMillis() : endEpoch);
        }

        Map<String, Long> response = Map.of("count", count);
        return ResponseEntity.ok(response);
    }

    @PostMapping("${admin-content.method.analytics-reels-count}")
    public Mono<List<PostCountResponse>> analyticsReelsCount(@RequestBody AnalyticsDto analyticsDto) {
        return adminService.getAnalyticsReelsCount(analyticsDto)
                .onErrorResume(e -> {
                    log.error("LOG :: Error occurred while getting reels count analytics data : {}",e.getMessage());
                    return Mono.error(e);
                });
    }

}
