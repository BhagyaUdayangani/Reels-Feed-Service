package com.highlight.post.entity.request;


import com.highlight.post.enums.UserRole;
import lombok.*;

@Getter
@Setter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class ShareRequestDto {

    private Long id;
    private Long childId;
    private String authUserId;
    private String token;
    private UserRole userType;
    private Boolean isPremium;
    private String caption;
    private Long createdAt;

}
