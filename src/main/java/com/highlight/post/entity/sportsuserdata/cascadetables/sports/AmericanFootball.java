package com.highlight.post.entity.sportsuserdata.cascadetables.sports;

import com.highlight.post.enums.sports.americanfootball.PositionsAmericanFootBall;
import lombok.*;
import org.springframework.data.mongodb.core.mapping.Field;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Setter
@Getter
public class AmericanFootball {

    private String arm;
    private String hand;
    @Field("positions")
    private PositionsAmericanFootBall positionsAmericanFootBall;
}
