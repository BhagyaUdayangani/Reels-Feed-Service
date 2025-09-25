package com.highlight.post.service;

import com.highlight.post.dto.HighlightModel;
import com.highlight.post.entity.Highlights;
import com.highlight.post.entity.request.ReelRequest;
import com.highlight.post.entity.request.ReelStatusRequest;
import com.highlight.post.entity.score_data.ReelScore;
import reactor.core.publisher.Mono;

import java.util.List;

public interface ReelsFeedRetrieveService {

    Mono<List<Long>> getReelIdsByUserDetails(ReelRequest reelRequest);

    Mono<List<Highlights>> checkReelsDeleteStatus(List<Long> reelIds);

    Mono<List<HighlightModel>> checkReelsStatus(ReelStatusRequest postStatusRequests);

    Mono<List<ReelScore>> getAllReels();
}
