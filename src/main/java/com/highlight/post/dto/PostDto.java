package com.highlight.post.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.highlight.post.enums.ContentType;
import com.highlight.post.enums.PostVisibility;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Builder
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PostDto {

    private Long id;
    private PostVisibility postVisibility;
    private String authUserId;
    private ContentType contentType;

}