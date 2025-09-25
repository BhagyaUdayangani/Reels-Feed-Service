package com.highlight.post.entity.redis;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.redis.core.RedisHash;

@Getter
@Setter
@Builder
@ToString
@AllArgsConstructor
@NoArgsConstructor
@RedisHash("reels_auth")
public class HighlightStorage {

    @Id
    private String authUserId;

}
