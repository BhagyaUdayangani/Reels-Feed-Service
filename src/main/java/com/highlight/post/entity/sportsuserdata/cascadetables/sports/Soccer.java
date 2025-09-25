package com.highlight.post.entity.sportsuserdata.cascadetables.sports;

import com.highlight.post.enums.sports.soccer.SoccerPositions;
import com.highlight.post.enums.sports.soccer.SoccerShoots;
import lombok.*;
import org.springframework.data.mongodb.core.mapping.Field;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Setter
@Getter
public class Soccer {

    @Field("soccer_position")
    private SoccerPositions soccerPositions;
    @Field("soccer_shoots")
    private SoccerShoots soccerShoots;

}
