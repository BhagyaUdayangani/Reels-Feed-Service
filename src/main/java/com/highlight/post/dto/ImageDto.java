package com.highlight.post.dto;

import lombok.*;

@Data
@Builder
@ToString
@AllArgsConstructor
@RequiredArgsConstructor
public class ImageDto {

    private String imageUrl;
    private String encryptUrl;

}
