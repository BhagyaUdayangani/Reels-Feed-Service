package com.highlight.post.dto;

import lombok.*;

@Getter
@Setter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class IsPinRequest {

    private Long id;
    private Boolean isPin;

}
