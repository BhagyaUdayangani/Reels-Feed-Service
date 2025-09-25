package com.highlight.post.entity.profiledata.cascadetables;

import lombok.*;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class CareerHighlight {

    private String profession;
    private long startTime;
    private long endTime;

}
