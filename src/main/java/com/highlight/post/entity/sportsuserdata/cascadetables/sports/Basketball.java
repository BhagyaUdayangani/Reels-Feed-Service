package com.highlight.post.entity.sportsuserdata.cascadetables.sports;

import com.highlight.post.enums.sports.basketball.BasketballPosition;
import com.highlight.post.enums.sports.basketball.BasketballShoots;
import lombok.*;
import org.springframework.data.mongodb.core.mapping.Field;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Setter
@Getter
@ToString
public class Basketball {
    private float wingspan;
    @Field("basket_ball_position")
    private BasketballPosition basketballPosition;
    @Field("basket_ball_shoots")
    private BasketballShoots basketballShoots;
}
