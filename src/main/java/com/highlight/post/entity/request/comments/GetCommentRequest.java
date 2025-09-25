package com.highlight.post.entity.request.comments;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class GetCommentRequest {

    private String userName;
    private long postId;
    private long pageSize;
    private long pageNumber;

}
