package com.highlight.post.entity.primary_user_data.cascadetables;

import lombok.*;


@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
@Builder
public class TeamsPlayed {

    private String teamId;
    private boolean isActive;
    private long start;
    private long end;
    private long createdDate;
    private long updatedDate;

}
