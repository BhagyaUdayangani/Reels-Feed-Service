package com.highlight.post.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.highlight.post.enums.ContentType;
import com.highlight.post.enums.LikeType;
import com.highlight.post.enums.Sport;
import lombok.*;

import java.util.List;
import java.util.Objects;

@Getter
@Setter
@Builder
@ToString
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class HighlightsDto {

    private long id;

    private String authUserId;

    private String videoUrl;

    private String thumbnailUrl;

    private String fullName;

    private Sport sport;

    private List<LikeType> likes;

    private String role;

    private String profileImageUrl;

    private String caption;

    private boolean premium;

    private boolean verified;

    @JsonInclude(JsonInclude.Include.NON_DEFAULT)
    private long referenceId;

    private Object referencePost;

    private long likesCount;

    private long shareCount;

    private long commentsCount;

    private Boolean status;

    private long createdAt;

    private long updatedAt;

    private Boolean isPin;

    private ContentType contentType;

    private Boolean isCommented;

    private Boolean isShared;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        HighlightsDto feedQueue = (HighlightsDto) o;
        return Objects.equals(id, feedQueue.id); // Assuming 'id' is unique
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

}

