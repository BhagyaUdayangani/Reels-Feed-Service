package com.highlight.post.dto;

import lombok.*;

@Setter
@Getter
@ToString
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModerationResponse {
    private boolean flagged;
    private String reason;
}
