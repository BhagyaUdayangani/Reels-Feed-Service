package com.highlight.post.entity.sportsuserdata.cascadetables.sports;

import com.highlight.post.enums.sports.hockey.HockeyPosition;
import com.highlight.post.enums.sports.hockey.HockeyShoots;
import lombok.*;
import org.springframework.data.mongodb.core.mapping.Field;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Setter
@Getter
public class IceHockey {

    @Field("hockey_position")
    private HockeyPosition iceHockeyPosition;
    @Field("hockey_shoots")
    private HockeyShoots iceHockeyShoots;
}
