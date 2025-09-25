package com.highlight.post.entity.request.comments;

import com.highlight.post.enums.ActionType;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UpdateActionRequest {

    private String userName;
    private String commentId;
    private ActionType actionType;
    private Boolean status;
    private String remark;

}
