package com.highlight.post.entity.comment_cascaded_tables;

import com.highlight.post.enums.LikeType;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;


@Getter
@Setter
@ToString
@Builder
public class Likes {

    private String authUserId;
    private LikeType likeType;
    private Boolean status;
    private Long createdAt;
    private Long updatedAt;

}
