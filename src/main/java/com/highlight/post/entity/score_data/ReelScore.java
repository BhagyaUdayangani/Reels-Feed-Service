package com.highlight.post.entity.score_data;

import com.highlight.post.enums.Sport;
import jakarta.persistence.Id;
import lombok.*;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.util.Set;

@Getter
@Setter
@Builder
@ToString
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "reel_score")
public class ReelScore {

    @Id
    private Long id;
    @Indexed
    @Field(name = "reel_id")
    private Long postId;
    @Indexed
    @Field(name = "user_id")
    private String userId;
    @Field(name = "total_score")
    private Double totalScore;
    @Indexed
    @Field(name = "sport")
    private Sport sport;
    @Indexed
    @Field(name = "country")
    private String country;
    @Indexed
    @Field(name = "second_sport")
    private Set<Sport> secondSport;
    @Field(name = "created_at")
    private Long createdAt;
    @Field(name = "updated_at")
    private Long updatedAt;

}
