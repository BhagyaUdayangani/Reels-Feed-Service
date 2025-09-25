package com.highlight.post.entity.request.comments;

import com.highlight.post.entity.comment_cascaded_tables.Actions;
import com.highlight.post.entity.comment_cascaded_tables.Likes;
import lombok.*;


@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class UpdateCommentRequest {

    private String userName;
    private String commentId;
    private String replyCommentId;
    private String content;
    private Likes like;
    private Actions action;

}
