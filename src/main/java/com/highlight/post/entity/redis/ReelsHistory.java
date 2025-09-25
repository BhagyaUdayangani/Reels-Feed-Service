package com.highlight.post.entity.redis;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.redis.core.RedisHash;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ToString
@Builder
@RedisHash("reels_history")
public class ReelsHistory {

    @Id
    private String authUserId;
    private List<Long> reelsId = new ArrayList<>();

}
