package com.highlight.post.entity.cascaded_tables;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.highlight.post.entity.comment_cascaded_tables.Actions;
import com.highlight.post.entity.comment_cascaded_tables.Likes;
import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.DBRef;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

@ToString
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Document(collection = "reels_comments")
public class Comment {

    @Id
    private String id;
    private String authUserId;
    private Long postId;
    private String content;
    @JsonIgnore
    @DBRef
    private List<Comment> replyComments;
    private List<Likes> likes;
    private Boolean isPremium;
    private Boolean status;
    private Boolean flagged = false;
    private List<Actions> actions;
    private Long createdAt;
    private Long updatedAt;
}
