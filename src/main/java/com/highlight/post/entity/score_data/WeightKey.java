package com.highlight.post.entity.score_data;

import lombok.*;
import org.springframework.data.mongodb.core.mapping.Field;

import java.io.Serializable;
import java.util.Objects;

@Getter
@Setter
@Builder
@ToString
@AllArgsConstructor
@NoArgsConstructor
public class WeightKey implements Serializable {

    @Field(name = "reel_id")
    private Long reelId;
    @Field(name = "user_name")
    private String userName;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        WeightKey that = (WeightKey) o;
        return Objects.equals(reelId, that.reelId) && Objects.equals(userName, that.userName);
    }

    @Override
    public int hashCode() {
        return Objects.hash(reelId, userName);
    }
}