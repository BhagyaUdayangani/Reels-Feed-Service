package com.highlight.post.dto;

import com.highlight.post.enums.LikeType;
import com.highlight.post.enums.Sport;
import com.highlight.post.enums.UserRole;
import lombok.*;

import java.util.List;

@Getter
@Setter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class LikeResponseDto {

    private String authUserId;
    private String profileImageUrl;
    private String fullName;
    private Sport sport;
    private UserRole role;
    private List<LikeType> likes;
    private Boolean premium;
    private Boolean verified;
    private Long likeId;

}
