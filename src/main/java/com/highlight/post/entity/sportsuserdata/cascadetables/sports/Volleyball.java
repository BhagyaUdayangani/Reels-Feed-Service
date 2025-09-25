package com.highlight.post.entity.sportsuserdata.cascadetables.sports;


import com.highlight.post.enums.sports.volleyball.VolleyballPosition;
import com.highlight.post.enums.sports.volleyball.VolleyballServes;
import lombok.*;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Setter
@Getter
public class Volleyball {

    private String wingspan;
    private VolleyballPosition volleyballPosition;
    private VolleyballServes volleyballServes;
}
