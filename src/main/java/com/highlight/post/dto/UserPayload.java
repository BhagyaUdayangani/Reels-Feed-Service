package com.highlight.post.dto;

import com.highlight.post.enums.Sport;
import lombok.*;

import java.util.Set;

@Getter
@Setter
@Builder
@ToString
@AllArgsConstructor
@NoArgsConstructor
public class UserPayload {

    private String userName;
    private Sport sport;
    private String country;
    private Set<Sport> secondarySport;

}
