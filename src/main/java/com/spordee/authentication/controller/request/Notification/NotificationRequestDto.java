package com.spordee.authentication.controller.request.Notification;

import com.highlight.post.entity.notification.request.NotificationRequestDataDto;
import com.highlight.post.enums.notification.NotificationTypes;
import com.highlight.post.enums.notification.Priority;
import lombok.*;

import java.io.Serializable;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
@Builder
public class NotificationRequestDto implements Serializable {

    private Long time;
    private Long templateId;
    private String templateName;
    private Priority priority;
    private NotificationRequestDataDto notificationData;
    private NotificationTypes type;
    private List<String> fcmTokens;
}
