package com.highlight.post.entity.comment_cascaded_tables;

import com.highlight.post.enums.ActionType;
import lombok.*;


@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Actions {

    private String authUserId;
    private ActionType actionType;
    private String remark;
    private Boolean status;
    private Long createdAt;
    private Long updatedAt;

}
