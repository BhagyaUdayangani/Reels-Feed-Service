package com.admin.service.dto;

import com.highlight.post.enums.ContentType;
import lombok.*;

@ToString
@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class FlaggedDto {

    private Long postId;
    private ContentType contentType;
    private boolean status;

}