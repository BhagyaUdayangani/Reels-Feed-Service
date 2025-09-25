package com.highlight.post.entity.sportsuserdata.cascadetables.sports;


import com.highlight.post.enums.sports.cricket.BatsPositions;
import com.highlight.post.enums.sports.cricket.BowlsPositions;
import com.highlight.post.enums.sports.cricket.CricketPositions;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.mongodb.core.mapping.Field;

@AllArgsConstructor
@Setter
@Getter
public class Cricket {
    @Field("cricket_position")
    private CricketPositions cricketPosition;

    @Field("bowl_position")
    private BowlsPositions bowls;

    @Field("bat_position")
    private BatsPositions bats;
}