package com.highlight.post.entity.request;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

import java.util.List;


@Getter
@Setter
@AllArgsConstructor
@RequiredArgsConstructor
public class ClubExtraDetailsRequest {

    private String userName;
    private List<Accomplishment> accomplishments;
    private List<String> values;
    private String teamGoal;





    @Getter
    @Setter
    @AllArgsConstructor
    @RequiredArgsConstructor
    public static class Accomplishment{
        private String accomplishment;
        private long year;
        private String match;
    }

}
