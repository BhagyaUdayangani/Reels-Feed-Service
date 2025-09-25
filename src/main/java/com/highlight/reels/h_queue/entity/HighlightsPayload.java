package com.highlight.reels.h_queue.entity;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.highlight.post.entity.cascaded_tables.Share;
import com.highlight.post.entity.cascaded_tables.Action;
import com.highlight.post.entity.cascaded_tables.Like;
import lombok.*;

import java.util.Set;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@ToString
@JsonInclude(JsonInclude.Include.NON_NULL)
public class HighlightsPayload {

    private long id;

    private String authUserId;

    private String token;

    private String fullName;

    private String userPosition;

    private String videoUrl;

    private Long referenceReelsId;

    private boolean status;

    private Set<Share> share;

    private Set<Like> likes;

    private Set<Action> actions;

    private long createdAt;

    private long updatedAt;

}
