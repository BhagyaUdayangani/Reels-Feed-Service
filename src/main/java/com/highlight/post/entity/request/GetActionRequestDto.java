package com.highlight.post.entity.request;

import com.highlight.post.enums.ActionType;
import lombok.*;

@Getter
@Setter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class GetActionRequestDto {

    private String userName;
    private long pageNumber;
    private long pageSize;
    private ActionType actionType;


}
