package com.highlight.post.config.kafka;

import com.admin.service.dto.FlaggedDto;
import com.highlight.post.entity.Highlights;
import com.highlight.post.entity.cascaded_tables.Action;
import com.highlight.post.entity.redis.HighlightStorage;
import com.highlight.post.enums.ActionType;
import com.highlight.post.repository.ActionRepository;
import com.highlight.post.repository.ReelStorageRepository;
import com.highlight.post.repository.ReelsRepository;
import com.highlight.post.service.RedisQueueService;
import com.spordee.searchengineservice.dto.request.register.UpdateBlockedUsers;
import com.spordee.user.dto.request.AdminDeleteRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

import static com.highlight.post.util.DateTimeUtility.getCurrentTimeInSec;

@RequiredArgsConstructor
@Component
@Slf4j
public class KafkaConsumer {

    private final ReelStorageRepository reelStorageRepository;

    private final RedisQueueService redisQueueService;

    private final ReelsRepository reelsRepository;
    private final ActionRepository actionRepository;

    @KafkaListener(topics = "${spring.kafka.topic.requests.get-auth}", groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "userServiceIdKafkaListenerContainerFactory")
    public void userServiceNewUser(String userName, Acknowledgment acknowledgment){
        HighlightStorage highlightStorage = HighlightStorage
                .builder()
                .authUserId(userName)
                .build();
        log.info("LOG :: User service AuthUserId received : {}",userName);
        reelStorageRepository.save(highlightStorage);
        acknowledgment.acknowledge();
        if(!redisQueueService.getReelsFromDefaultQueue().isEmpty()){
            redisQueueService
                    .getReelsFromDefaultQueue()
                    .forEach(reel -> redisQueueService.rightPush(userName, reel));
        }
    }

    @KafkaListener(topics = "${spring.kafka.topic.requests.report.reel}", groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "unBlockKafkaListenerContainerFactory")
    public void unBlockPost(List<FlaggedDto> flaggedDtoList, Acknowledgment acknowledgment){
        for (FlaggedDto flaggedDto : flaggedDtoList) {
            log.info("LOG :: Reel unblocking flaggedDto received : {}", flaggedDto);
            Optional<Highlights> highlightsOptional = reelsRepository.findById(flaggedDto.getPostId());
            if (highlightsOptional.isPresent()) {
                Highlights highlights = highlightsOptional.get();
                highlights.setFlagged(flaggedDto.isStatus());
                highlights.setUpdatedAt(getCurrentTimeInSec());
                reelsRepository.save(highlights);
                log.info("LOG :: Reel with postId {} has been unblocked", flaggedDto.getPostId());
            } else {
                log.warn("LOG :: Reel with postId {} not found for unblocking", flaggedDto.getPostId());
            }
        }
        acknowledgment.acknowledge();
    }


    @KafkaListener(topics = "${spring.kafka.topic.requests.report.admin-delete-user}", groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "deleteKafkaListenerContainerFactory")
    public void adminDeleteUser(AdminDeleteRequest adminDeleteRequest, Acknowledgment acknowledgment){
        log.info("LOG :: Admin delete user request received : {}", adminDeleteRequest);
        List<Highlights> posts = reelsRepository.findByAuthUserId(adminDeleteRequest.getAuthUserId());
        log.info("LOG :: authUserId {} has {} reels", adminDeleteRequest.getAuthUserId(), posts.size());
        if(!posts.isEmpty()){
            for (Highlights post : posts) {
                post.setStatus(false);
                post.setUpdatedAt(getCurrentTimeInSec());
                reelsRepository.save(post);
                log.info("LOG :: Reels with postId {} has been deleted by admin", post.getId());
            }
        } else {
            log.warn("LOG :: No reels found for user with authUserId {}", adminDeleteRequest.getAuthUserId());
        }
        List<Action> actions = actionRepository.findByUserNameAndActionType(adminDeleteRequest.getAuthUserId(), ActionType.REPORT);
        log.info("LOG :: Admin delete user : {} , actions : {}", adminDeleteRequest.getAuthUserId(), actions.size());
        actionRepository.deleteAll(actions);

        acknowledgment.acknowledge();

    }


    @KafkaListener(topics = "${spring.kafka.topic.requests.delete-user}", groupId = "${spring.kafka.consumer.group-id}",
            containerFactory = "deleteUserKafkaListenerContainerFactory")
    public void adminDeleteUser(UpdateBlockedUsers updateBlockedUsers, Acknowledgment acknowledgment){
        log.info("LOG :: user delete own account request received : {}", updateBlockedUsers);
        List<Action> actions = actionRepository.findByUserNameAndActionType(updateBlockedUsers.getAuthUserId(), ActionType.REPORT);
        log.info("LOG :: user : {} , actions : {}", updateBlockedUsers.getAuthUserId(), actions.size());
        actionRepository.deleteAll(actions);
        acknowledgment.acknowledge();
    }

}
