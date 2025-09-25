package com.highlight.post.entity.request;

import com.highlight.post.enums.UserRole;
import lombok.*;

import java.util.List;

@Getter
@Setter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class LikeRequestDto {

    private String userName;
    private UserRole userType;
    private List<LikeRequest> likes;

}
