package com.highlight.post.entity.request.comments;

import lombok.*;

@Builder
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CommentRequestDto {

    private String userName;
    private String content;
    private long postId;
    private String commentId;

}
