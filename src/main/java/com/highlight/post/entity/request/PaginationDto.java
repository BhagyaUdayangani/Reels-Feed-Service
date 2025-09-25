package com.highlight.post.entity.request;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PaginationDto {

    private long pageSize;
    private long pageNumber;

}
