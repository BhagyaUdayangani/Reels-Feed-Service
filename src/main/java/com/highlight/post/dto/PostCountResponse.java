package com.highlight.post.dto;

import lombok.*;

@Getter
@Setter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class PostCountResponse {

    private String authUserId;
    private Long totalCount;
    private Long monthlyCount;

}
