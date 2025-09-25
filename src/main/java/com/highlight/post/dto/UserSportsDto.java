package com.highlight.post.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.highlight.post.entity.sportsuserdata.cascadetables.sports.*;
import lombok.*;

@Getter
@Setter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserSportsDto {

    private Soccer soccer;
    private Basketball basketball;
    private Cricket cricket;
    private AmericanFootball americanFootball;
    private IceHockey iceHockey;
    private Baseball baseball;
    private Rugby rugby;
    private Volleyball volleyball;
    private FieldHockey fieldHockey;
    private Lacrosse lacrosse;
}

