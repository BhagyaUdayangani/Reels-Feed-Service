package com.highlight.post.entity.sportsuserdata.cascadetables.sports;

import com.highlight.post.enums.sports.field_hockey.FieldHockeyPosition;
import com.highlight.post.enums.sports.field_hockey.FieldHockeyShoots;
import lombok.*;

import java.io.Serializable;

@AllArgsConstructor
@NoArgsConstructor
@Builder
@Setter
@Getter
public class FieldHockey implements Serializable {

    private FieldHockeyPosition fieldHockeyPosition;
    private FieldHockeyShoots fieldHockeyShoots;

}
