package com.highlight.post.entity.notification.request;


import com.fasterxml.jackson.annotation.JsonInclude;
import com.highlight.post.entity.notification.data.PushNotificationDataDto;
import com.highlight.post.entity.notification.data.SMSDataDto;
import com.highlight.post.entity.notification.data.ScheduledRequestsDataDto;
import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ToString
@JsonInclude(JsonInclude.Include.NON_NULL)
public class NotificationRequestDataDto {
    private SMSDataDto smsData;
    private PushNotificationDataDto pushNotificationData;
    private ScheduledRequestsDataDto scheduledRequestsData;
}
