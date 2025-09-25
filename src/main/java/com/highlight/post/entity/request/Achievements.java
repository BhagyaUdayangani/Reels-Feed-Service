package com.highlight.post.entity.request;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.ToString;

@Data
@ToString
@AllArgsConstructor
@RequiredArgsConstructor
public class Achievements {

    private String achievement;
    private long year;
    private String match;

}
