package com.highlight.post.dto;

import lombok.*;

import java.util.List;

@Getter
@Setter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class PostResponse {

    private List<HighlightsDto> posts;
    private Long totalCount;
}
