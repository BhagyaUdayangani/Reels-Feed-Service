package com.highlight.post.dto;

import lombok.*;

@Getter
@Setter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class CreateReels {

    private String videoUrl;
    private String thumbnailUrl;
    private String caption;

}
