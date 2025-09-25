package com.highlight.post.dto;

import com.highlight.post.enums.Sport;
import lombok.*;

@Getter
@Setter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class UserDetails {

    private String authUserId;
    private String profileImageUrl;
    private String fullName;
    private Sport sport;
    private String role;
    private Boolean premium;
    private Boolean verified;

}
