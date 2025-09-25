package com.highlight.post.dto;

import com.highlight.post.enums.LikeType;
import com.highlight.post.enums.Sport;
import lombok.*;

import java.util.List;

@Getter
@Setter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class CommentDto {

    private Long postId;
    private String commentId;
    private String userName;
    private String content;
    private Long likesCount;
    private String role;
    private List<LikeType> likes;
    private Sport sport;
    private Long replyCount;
    private String profileImageUrl;
    private Boolean isPremium;
    private Boolean isVerified;
    private String fullName;
    private Long createdAt;
    private Long updatedAt;
}
