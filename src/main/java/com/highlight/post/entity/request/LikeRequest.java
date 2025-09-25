package com.highlight.post.entity.request;

import com.highlight.post.enums.LikeType;
import lombok.*;

import java.util.List;

@Getter
@Setter
@Builder
@ToString
@AllArgsConstructor
@NoArgsConstructor
public class LikeRequest {

    private Long id;
    private List<LikeType> likes;

}
