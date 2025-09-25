package com.highlight.post.dto;

import lombok.*;

@Getter
@Setter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class LikeRequest {

    private Long id;
    private long pageSize;
    private long pageNumber;

}
