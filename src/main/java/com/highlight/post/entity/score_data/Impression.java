package com.highlight.post.entity.score_data;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

@Getter
@Setter
@Builder
@ToString
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "impressions")
public class Impression {

    @Id
    private Long id;
    @Indexed
    @Field(name = "reel_id")
    private Long reelId;
    private String userName;
    private Integer impressions;
    private Boolean status;
    @Field(name = "created_at")
    private Long createdAt;
    @Field(name = "updated_at")
    private Long updatedAt;

}
