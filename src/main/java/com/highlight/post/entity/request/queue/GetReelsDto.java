package com.highlight.post.entity.request.queue;

import com.highlight.post.entity.primary_user_data.PrimaryUserDetails;
import lombok.*;


@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@ToString
public class GetReelsDto {
    private String authUserId;
    private Integer noOfPosts;
    private PrimaryUserDetails primaryUserDetails;
}
