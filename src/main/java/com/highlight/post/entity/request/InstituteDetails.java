package com.highlight.post.entity.request;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.ToString;

@Data
@ToString
@AllArgsConstructor
@RequiredArgsConstructor
public class InstituteDetails {

    private String institute;
    private String typeOfInstitute;
    private long startTime;
    private long endTime;

}
