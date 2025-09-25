package com.highlight.post.entity.request.comments;

import com.highlight.post.enums.LikeType;
import lombok.*;


@Getter
@Setter
@ToString
public class LikeRequest {

    private Long postId;
    private String userName;
    private String commentId;
    private LikeType likeType;
    private Boolean status;

}
