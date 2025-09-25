package com.highlight.post.entity.sportsuserdata.cascadetables.sports;

import com.highlight.post.enums.sports.rugby.KickRugby;
import com.highlight.post.enums.sports.rugby.RugbyPosition;
import com.highlight.post.enums.sports.rugby.RugbyPreferredCode;
import lombok.*;
import org.springframework.data.mongodb.core.mapping.Field;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Setter
@Getter
public class Rugby {
    @Field("rugby_position")
    private RugbyPosition rugbyPosition;
    @Field("kick")
    private KickRugby kickRugby;

    @Field("preferred_code")
    private RugbyPreferredCode preferredCode;
    private float wingspan;
}