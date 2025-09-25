package com.highlight.post.dto;

import lombok.*;

import java.util.List;

@Setter
@Getter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class ModerationRequest {

    private String text;
    private List<String> texts;

}
