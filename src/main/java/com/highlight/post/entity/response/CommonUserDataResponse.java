package com.highlight.post.entity.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.highlight.post.enums.StatusType;
import lombok.*;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CommonUserDataResponse {
    private StatusType status;
    private ReturnAllTableDataResponse data;
    private MetaData meta;

}
