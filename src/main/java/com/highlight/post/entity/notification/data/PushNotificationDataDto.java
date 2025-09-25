package com.highlight.post.entity.notification.data;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.highlight.post.enums.ContentType;
import com.highlight.post.enums.notification.PushNotificationType;
import lombok.*;

import java.util.List;

@Getter
@Setter
@ToString
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PushNotificationDataDto {
//    @NOTE
    private String userInteraction;
    private List<String> deviceId;
    private PushNotificationType pushNotificationType;
    private ContentType contentType;
    // data
    //who likes the post [name]
    // @NOTE
    //  LIKE_COMMENT_OTHER_USER
    //  REPLY_COMMENT_OTHER_USER
    private String otherUserId; // fullName
    private String userInteractionBy;
    private String actionByUserId;
    private String reaction;
    private String notificationTitle;
    private String notificationBody;

    private Long postId;
}


