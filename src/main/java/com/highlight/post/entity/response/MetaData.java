package com.highlight.post.entity.response;

import com.highlight.post.enums.CommonMessages;
import lombok.*;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MetaData {
    private boolean error;
    private CommonMessages message;
    private int statusCode;
    private String description;

}

