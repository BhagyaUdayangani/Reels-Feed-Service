package com.highlight.post.entity.profiledata.cascadetables;

import lombok.*;

@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserExperience {

    private String position;
    private String userName;
    private String joinedDate;
    private String leftDate;
    private String createdDate;
    private String updatedDate;
}
