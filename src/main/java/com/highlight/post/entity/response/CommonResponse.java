package com.highlight.post.entity.response;


import com.highlight.post.enums.StatusType;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ToString
@Builder
public class CommonResponse {
    private StatusType status;
    private Object data;
    private MetaData meta;


}
