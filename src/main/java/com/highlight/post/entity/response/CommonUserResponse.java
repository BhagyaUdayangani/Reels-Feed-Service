package com.highlight.post.entity.response;

import com.highlight.post.enums.StatusType;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ToString
@Builder
public class CommonUserResponse<T> {
    private StatusType status;
    private T data;
    private MetaData meta;


}

