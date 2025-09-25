package com.highlight.post.service;

import com.highlight.post.enums.ContentType;
import com.highlight.post.enums.notification.PushNotificationType;
import org.springframework.stereotype.Service;

@Service
public interface NotificationService {

    void sendNotification(PushNotificationType type, String actionUser, String actionByUser, ContentType contentType, String actionByUserId, Long postId);
    void sendLikeNotification(PushNotificationType type, String actionUser, String actionByUser, ContentType contentType, String actionByUserId,Long postId);
    void sendShareNotification(PushNotificationType type, String actionUser, String actionByUser,Long postId, String actionByUserId);
    void sendLikeCommentOtherUserPost(String actionUser, String actionByUser, Long postId, String otherUserId, String actionByUserId);
    void sendRelyCommentOtherUserPost(String actionUser, String actionByUser, Long postId,String otherUserId, String actionByUserId);
}
