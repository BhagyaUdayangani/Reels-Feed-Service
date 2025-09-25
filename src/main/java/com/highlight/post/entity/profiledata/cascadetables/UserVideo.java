package com.highlight.post.entity.profiledata.cascadetables;

import com.highlight.post.enums.UserVideoType;
import lombok.*;

@AllArgsConstructor
@Builder
@NoArgsConstructor
@Setter
@Getter
public class UserVideo {

    private boolean isActive;
    private UserVideoType userVideoType;
    private String userName;
    private String description;
    private String createdDate;
    private String updatedDate;

}
