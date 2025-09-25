package com.highlight.post.entity.sportsuserdata.cascadetables.sports;


import com.highlight.post.enums.sports.lacrosse.LacrossePosition;
import com.highlight.post.enums.sports.lacrosse.LacrossePreferredCode;
import com.highlight.post.enums.sports.lacrosse.LacrosseShoots;
import lombok.*;

import java.io.Serializable;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Setter
@Getter
public class Lacrosse implements Serializable {

    private LacrossePosition lacrossePosition;
    private LacrosseShoots lacrosseShoots;
    private LacrossePreferredCode preferredCode;
}
