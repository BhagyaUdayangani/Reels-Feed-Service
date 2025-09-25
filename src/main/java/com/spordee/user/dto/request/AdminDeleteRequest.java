package com.spordee.user.dto.request;

import lombok.*;

@Getter
@Setter
@ToString
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminDeleteRequest {

    private String authUserId;
    private Boolean isBlocked;

}
