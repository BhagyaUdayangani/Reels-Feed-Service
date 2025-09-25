package com.highlight.post.service.impl;

import com.highlight.post.entity.redis.HighlightStorage;
import com.highlight.post.repository.ReelStorageRepository;
import com.highlight.post.service.RedisQueueService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RedisQueueServiceImpl implements RedisQueueService {

    private static final String DEFAULT_QUEUE = "DEFAULT_REELS";
    private final ReelStorageRepository reelStorageRepository;
    private final RedisTemplate<String, String> redisTemplate;

    private String generateUserKey(String userId) {
        return "Reels - " + userId;
    }

    @Override
    public void leftPush(String authUserId, String reelId) {
        redisTemplate.opsForList().leftPush(generateUserKey(authUserId), reelId);
    }

    @Override
    public void rightPush(String authUserId, String reelId) {
        redisTemplate.opsForList().rightPush(generateUserKey(authUserId), reelId);
    }

    @Override
    public Long sizeOfQueue(String authUserId) {
        return redisTemplate.opsForList().size(generateUserKey(authUserId));
    }

    @Override
    public Long sizeOfDefaultQueue() {
        return sizeOfQueue(DEFAULT_QUEUE);
    }

    @Override
    public List<String> getReelsFromDefaultQueue() {
        return getReelsFromQueue(DEFAULT_QUEUE, null);
    }

    @Override
    public String rightPop(String authUserId) {
        return redisTemplate.opsForList().rightPop(generateUserKey(authUserId));
    }

    @Override
    public List<String> rightPop(String authUserId, Long count) {
        return redisTemplate.opsForList().rightPop(generateUserKey(authUserId), count);
    }

    @Override
    public List<String> getReelsForAuthUserId(String authUserId, Long size) {
        ensureUserStorageExists(authUserId);
        return getReelsFromQueue(authUserId, size);
    }

    /**
     * Retrieves reels from a queue with a given size limit.
     *
     * @param userId the user ID or queue key
     * @param size   the maximum number of reels to fetch
     * @return the list of reels from the queue
     */
    private List<String> getReelsFromQueue(String userId, Long size) {
        String key = generateUserKey(userId);
        long endRange = (size != null && size > 0) ? size - 1 : -1;
        List<String> reels = redisTemplate.opsForList().range(key, 0, endRange);
        return reels != null ? reels : Collections.emptyList();
    }

    /**
     * Ensures that the user has an existing storage in the repository.
     *
     * @param authUserId the authenticated user ID
     */
    private void ensureUserStorageExists(String authUserId) {
        reelStorageRepository.findByAuthUserId(authUserId).orElseGet(() ->
                reelStorageRepository.save(HighlightStorage.builder().authUserId(authUserId).build())
        );
    }
}