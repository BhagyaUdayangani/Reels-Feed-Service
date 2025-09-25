package com.highlight.post.entity;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.highlight.post.entity.cascaded_tables.Action;
import com.highlight.post.entity.cascaded_tables.Like;
import com.highlight.post.entity.cascaded_tables.Share;
import jakarta.persistence.*;
import lombok.*;

import java.io.Serializable;
import java.util.Set;

@Getter
@Setter
@Builder
@ToString(exclude = {"referencePost", "sharedPost", "share", "likes", "actions"})
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "reels")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Highlights implements Serializable {

    @Id
    @Column(name = "reels_id")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column(name = "auth_user_id")
    private String authUserId;

    @Column(name = "video_url", length = 500)
    private String videoUrl;

    @Column(name = "thumbnail_url")
    private String thumbnailUrl;

    @Column(name = "caption")
    private String caption;

    @Column(name = "is_pin")
    private Boolean isPin;

    @JsonBackReference
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "reference_reel_id")
    private Highlights referencePost;

    @JsonManagedReference
    @OneToMany(mappedBy = "referencePost", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    private Set<Highlights> sharedPost;

    @JsonManagedReference
    @OneToMany(mappedBy = "highlights", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    private Set<Share> share;

    @JsonManagedReference
    @OneToMany(mappedBy = "highlights", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    private Set<Like> likes;

    @JsonManagedReference
    @OneToMany(mappedBy = "highlights", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    private Set<Action> actions;

    @Column(nullable = false)
    private Boolean status;

    @Column(nullable = false, columnDefinition = "BOOLEAN DEFAULT FALSE")
    private Boolean flagged = false;

    @Column(name = "created_at")
    private long createdAt;

    @Column(name = "updated_at")
    private long updatedAt;

}
