package com.highlight.post.dto;

import com.highlight.post.entity.cascaded_tables.Action;
import com.highlight.post.entity.cascaded_tables.Like;
import com.highlight.post.entity.cascaded_tables.Share;
import com.highlight.post.entity.Highlights;
import com.highlight.post.enums.LikeType;
import com.highlight.post.enums.Sport;
import lombok.*;

import java.util.List;
import java.util.Set;

@Getter
@Setter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
public class HighlightModel {

    private long id;
    private String authUserId;
    private String videoUrl;
    private String thumbnailUrl;
    private String caption;
    private Highlights referencePost;
    private Set<Highlights> sharedPost;
    private Set<Share> share;
    private Set<Like> likes;
    private Set<Action> actions;
    private Boolean isPin;
    private Boolean status;
    private long createdAt;
    private long updatedAt;
    private String fullName;
    private Sport sport;
    private List<LikeType> likeTypes;
    private String role;
    private String profileImageUrl;
    private boolean isPremium;
    private boolean isVerified;
    private long likesCount;
    private long shareCount;
    private long commentsCount;

}
