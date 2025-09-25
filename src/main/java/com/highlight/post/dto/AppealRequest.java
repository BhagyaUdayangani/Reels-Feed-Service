package com.highlight.post.dto;

import com.highlight.post.enums.ContentType;
import lombok.*;

@Getter
@Setter
@ToString
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AppealRequest {

    private Long postId;
    private String authUserId;
    private boolean isPremium;
    private String appealReason;
    private ContentType contentType;

}
