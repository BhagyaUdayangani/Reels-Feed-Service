package com.highlight.post.entity.sportsuserdata.cascadetables.sports;

import com.highlight.post.enums.sports.baseball.BaseBallPosition;
import com.highlight.post.enums.sports.baseball.BaseBallThrows;
import com.highlight.post.enums.sports.baseball.BatsBaseBall;
import lombok.*;
import org.springframework.data.mongodb.core.mapping.Field;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Setter
@Getter
public class Baseball {

    @Field("position")
    private BaseBallPosition baseBallPosition;
    @Field("bats")
    private BatsBaseBall batsBaseBall;
    @Field("throws")
    private BaseBallThrows throwHand;

}
