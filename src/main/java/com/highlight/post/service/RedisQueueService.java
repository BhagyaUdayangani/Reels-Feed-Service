package com.highlight.post.service;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public interface RedisQueueService {

    void leftPush(String authUserId, String reelId);

    void rightPush(String authUserId, String reelId);

    Long sizeOfQueue(String authUserId);

    Long sizeOfDefaultQueue();

    List<String> getReelsFromDefaultQueue();

    String rightPop(String authUserId);

    List<String> rightPop(String authUserId, Long count) ;

    List<String> getReelsForAuthUserId(String authUserId, Long size);
}
