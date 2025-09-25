package com.highlight.post.entity.notification.data;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString
public class ScheduledRequestsDataDto {
    private Boolean status;
    private String requestId;
}