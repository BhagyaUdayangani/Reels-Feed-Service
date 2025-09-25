package com.highlight.post.entity.notification.data;

import lombok.*;

@Getter
@Setter
@ToString
@AllArgsConstructor
@NoArgsConstructor
public class SMSDataDto {

    private String otpCode;
    private String receiverContactNumber;
    private String message;
}
