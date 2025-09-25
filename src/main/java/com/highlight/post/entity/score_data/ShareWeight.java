package com.highlight.post.entity.score_data;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

import java.io.Serializable;

@Getter
@Setter
@Builder
@ToString
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "share_weight")
public class ShareWeight implements Serializable {

    @Id
    private WeightKey id;

    @Field(name = "score")
    private Double score;

    @Field(name = "status")
    private Boolean status;

    @Field(name = "created_at")
    private Long createdAt;

    @Field(name = "updated_at")
    private Long updatedAt;

}
