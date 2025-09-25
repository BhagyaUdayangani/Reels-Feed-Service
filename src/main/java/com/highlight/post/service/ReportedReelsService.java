package com.highlight.post.service;

import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

@Service
public interface ReportedReelsService {

    Mono<Map<String, Long>> getReportCountsForReels(List<String> authUserIds);

}
