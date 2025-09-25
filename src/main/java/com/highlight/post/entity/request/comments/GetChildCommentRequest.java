package com.highlight.post.entity.request.comments;


import lombok.*;

@Getter
@Setter
public class GetChildCommentRequest {

    private String userName;
    private String parentId;
    private long pageNumber;
    private long pageSize;

}
