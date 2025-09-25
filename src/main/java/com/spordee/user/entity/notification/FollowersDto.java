package com.spordee.user.entity.notification;

import com.highlight.post.enums.ContentType;
import com.highlight.post.enums.notification.PushNotificationType;
import lombok.*;

@Getter
@Setter
@ToString
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FollowersDto {

    private String authUserId;
    private String exceptAuthUserId;
    private Long postId;
    private ContentType contentType;
    private PushNotificationType pushNotificationType;

}
