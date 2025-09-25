package com.highlight.post.entity.request;


import com.highlight.post.enums.ActionType;
import lombok.*;

@Getter
@Setter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class ActionRequestDto {

    private Long actionId;
    private Long id;
    private String authUserId;
    private String token;
    private ActionType actionType;
    private String reportDescription;
    private Boolean status;
    private Long createdAt;

}
