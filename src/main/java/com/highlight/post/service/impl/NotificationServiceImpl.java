package com.highlight.post.service.impl;

import com.highlight.post.annotation.TrackExecutionTime;
import com.highlight.post.config.kafka.KafkaProducer;
import com.highlight.post.entity.notification.request.NotificationRequestDataDto;
import com.highlight.post.entity.notification.data.PushNotificationDataDto;
import com.highlight.post.enums.ContentType;
import com.spordee.authentication.controller.request.Notification.NotificationRequestDto;
import com.highlight.post.enums.notification.NotificationTypes;
import com.highlight.post.enums.notification.Priority;
import com.highlight.post.enums.notification.PushNotificationType;
import com.highlight.post.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationServiceImpl implements NotificationService {

    private final KafkaProducer kafkaProducer;

    @TrackExecutionTime
    @Override
    public void sendNotification(PushNotificationType type, String actionUser, String actionByUser, ContentType contentType, String actionByUserId, Long postId) {
        log.info("LOG:: NotificationServiceImpl sendNotification Comment and share Request");

        PushNotificationDataDto dataDto = PushNotificationDataDto.builder()
                .pushNotificationType(type)
                .userInteraction(actionUser)
                .userInteractionBy(actionByUser)
                .actionByUserId(actionByUserId)
                .contentType(contentType)
                .postId(postId)
                .build();

        sendNotificationMessage(type, dataDto);
    }

    @TrackExecutionTime
    @Override
    public void sendLikeNotification(PushNotificationType type, String actionUser, String actionByUser, ContentType contentType, String actionByUserId, Long postId) {
        log.info("LOG:: NotificationServiceImpl sendNotification Like Request");

        PushNotificationDataDto dataDto = PushNotificationDataDto.builder()
                .pushNotificationType(type)
                .userInteraction(actionUser) // post's user -> authUserId
                .userInteractionBy(actionByUser) // who is liking his post fullName
                .contentType(contentType)
                .actionByUserId(actionByUserId) // who is liking his post authUserId (principal getName)
                .postId(postId)
                .build();

        sendNotificationMessage(type, dataDto);
    }

    @TrackExecutionTime
    @Override
    public void sendShareNotification(PushNotificationType type, String actionUser, String actionByUser,Long postId, String actionByUserId) {
        log.info("LOG:: NotificationServiceImpl sendNotification Share Request");

        PushNotificationDataDto dataDto = PushNotificationDataDto.builder()
                .pushNotificationType(type)
                .userInteraction(actionUser)
                .userInteractionBy(actionByUser)
                .contentType(ContentType.REELS)
                .actionByUserId(actionByUserId)
                .postId(postId)
                .build();

        sendNotificationMessage(type, dataDto);
    }

    @TrackExecutionTime
    @Override
    public void sendLikeCommentOtherUserPost(String actionUser, String actionByUser, Long postId, String otherUserId, String actionByUserId) {
        log.info("LOG :: sendLikeCommentOtherUserPost ..........");
//        "[Username] liked your comment on [OtherUser]'s post.
        PushNotificationDataDto dataDto = PushNotificationDataDto.builder()
                .pushNotificationType(PushNotificationType.LIKE_COMMENT_OTHER_USER)
                .otherUserId(otherUserId) //fullName // need to check the post authUserId
                .userInteractionBy(actionByUser) //fullName
                .userInteraction(actionUser) //authUserId
                .contentType(ContentType.REELS)
                .postId(postId)
                .build();
        log.info("LOG :: dataDTO : {}",dataDto);

        sendNotificationMessage(PushNotificationType.LIKE_COMMENT_OTHER_USER, dataDto);

    }

    @TrackExecutionTime
    @Override
    public void sendRelyCommentOtherUserPost(String actionUser, String actionByUser, Long postId, String otherUserId, String actionByUserId) {
        log.info("LOG:: send Rely Comment Other User Post ..........");

        //        "[Username] replied to your comment on [OtherUser]'s post.
        PushNotificationDataDto dataDto = PushNotificationDataDto.builder()
                .pushNotificationType(PushNotificationType.REPLY_COMMENT_OTHER_USER)
                .otherUserId(otherUserId) //fullName // need to check the post authUserId
                .userInteractionBy(actionByUser) //fullName
                .userInteraction(actionUser) //authUserId
                .contentType(ContentType.REELS)
                .postId(postId)
                .build();

        sendNotificationMessage(PushNotificationType.REPLY_COMMENT_OTHER_USER, dataDto);
    }

    private void sendNotificationMessage(PushNotificationType type, PushNotificationDataDto dataDto) {
        NotificationRequestDto notificationRequestDto = NotificationRequestDto.builder()
                .time(System.currentTimeMillis())
                .priority(Priority.P1)
                .templateName(type.toString())
                .notificationData(NotificationRequestDataDto.builder().pushNotificationData(dataDto).build())
                .type(NotificationTypes.PUSH_NOTIFICATIONS)
                .build();

        kafkaProducer.sendMessage(notificationRequestDto);
    }
}
