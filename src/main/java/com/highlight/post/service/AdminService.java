package com.highlight.post.service;

import com.admin.service.dto.ReportDto;
import com.highlight.post.dto.AnalyticsDto;
import com.highlight.post.dto.AppealRequest;
import com.highlight.post.dto.PostCountResponse;
import com.highlight.post.entity.Highlights;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.security.Principal;
import java.util.List;

@Service
public interface AdminService {

    Mono<Highlights> getContentByPostId(Long postId);

    long countAllReels();

    long countReelsBetweenEpochs(long startEpoch, long endEpoch);

    void createReportDtoForReels(Highlights highlights);

    Mono<List<PostCountResponse>> getAnalyticsReelsCount(AnalyticsDto analyticsDto);

    boolean isReelLimitReached(AppealRequest appealRequest, Principal principal);

}
