package com.highlight.post.entity.request.comments;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DeleteRequest {

    private String userName;
    private String commentId;

}
