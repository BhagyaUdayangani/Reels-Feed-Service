package com.highlight.post.controller;

import com.highlight.post.annotation.CurrentUser;
import com.highlight.post.annotation.TrackExecutionTime;
import com.highlight.post.dto.AppealRequest;
import com.highlight.post.dto.HighlightModel;
import com.highlight.post.entity.Highlights;
import com.highlight.post.entity.request.ReelRequest;
import com.highlight.post.entity.request.ReelStatusRequest;
import com.highlight.post.entity.score_data.ReelScore;
import com.highlight.post.enums.Message;
import com.highlight.post.enums.Status;
import com.highlight.post.service.AdminService;
import com.highlight.post.service.ReelsFeedRetrieveService;
import com.highlight.post.service.ReportedReelsService;
import com.highlight.post.util.CustomResponseHandler;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Mono;

import java.security.Principal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("${reels.header}")
@RequiredArgsConstructor
@Slf4j
public class ReelsFeedController {

    private final ReelsFeedRetrieveService reelsFeedRetrieveService;
    private final ReportedReelsService reportedReelsService;
    private final AdminService adminService;

    @TrackExecutionTime
    @PostMapping("${reels.method.get.reels.queue}")
    public Mono<List<Long>> getReelIdsByUserDetails(@Valid @RequestBody ReelRequest reelRequest) {
        return reelsFeedRetrieveService.getReelIdsByUserDetails(reelRequest)
                .onErrorResume(throwable -> {
                    log.error("LOG:: Error occurred while retrieving reels: {}", throwable.getMessage());
                    return Mono.empty();
                });
    }

    @TrackExecutionTime
    @PostMapping("${reels.method.get.reels.status-delete}")
    public Mono<ResponseEntity<Object>> checkReelsDeleteStatus(@RequestBody ReelStatusRequest reelStatusRequest){
        return reelsFeedRetrieveService.checkReelsDeleteStatus(reelStatusRequest.getReelIds())
                .map(ids -> CustomResponseHandler.responseBuilder(
                        Status.STATUS_SUCCESS,
                        ids.stream().map(Highlights::getId).toList(),
                        HttpStatus.OK,
                        false,
                        Message.REQUEST_SUCCESS,
                        ""))
                .onErrorResume(throwable -> {
                    log.error("LOG:: Error occurred while checking reels delete status: {}", throwable.getMessage());
                    return Mono.just(CustomResponseHandler.responseBuilder(
                            Status.STATUS_FAILURE,
                            throwable.getMessage(),
                            HttpStatus.INTERNAL_SERVER_ERROR,
                            true,
                            Message.REQUEST_FAILURE,
                            ""));
                });
    }

    @TrackExecutionTime
    @PostMapping("${reels.method.get.reels.status}")
    public Mono<List<HighlightModel>> checkPostsStatus(@RequestBody ReelStatusRequest statusRequests){
        return reelsFeedRetrieveService.checkReelsStatus(statusRequests)
                .onErrorResume(throwable -> {
                    log.error("LOG:: Error occurred while checking reels status: {}", throwable.getMessage());
                    return Mono.empty();
                });
    }

    /************************** For Reels Admin Service **************************/
    @TrackExecutionTime
    @PostMapping("${reels.method.get.reels.count}")
    public Mono<Map<String, Long>> getReportCountsForReels(@RequestBody List<String> authUserIds){
        return reportedReelsService.getReportCountsForReels(authUserIds)
                .onErrorResume(throwable -> {
                    log.error("LOG:: Error occurred while getting Report Counts For Reels: {}", throwable.getMessage());
                    return Mono.empty();
                });
    }

    @PostMapping("${reels.method.get.get-limit}")
    public boolean isReelLimitReached(@RequestBody AppealRequest appealRequest, @CurrentUser Principal principal) {
        return adminService.isReelLimitReached(appealRequest, principal);
    }

    /************************** For POST-Service **************************/
    @TrackExecutionTime
    @GetMapping("${reels.method.get.reels.get-all-reels}")
    public Mono<List<ReelScore>> getAllReels() {
        return reelsFeedRetrieveService.getAllReels()
                .onErrorResume(throwable -> {
                    log.error("LOG:: Error occurred while retrieving all reels: {}", throwable.getMessage());
                    return Mono.empty();
                });
    }
}
