package com.highlight.post.entity.cascaded_tables;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.highlight.post.entity.Highlights;
import com.highlight.post.enums.LikeType;
import jakarta.persistence.*;
import lombok.*;

import java.io.Serializable;
import java.util.List;

@Getter
@Setter
@Builder
@ToString
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "reels_likes", indexes = {
        @Index(name = "idx_user_name", columnList = "user_name"),
        @Index(name = "idx_reels_id", columnList = "reels_id")
}, uniqueConstraints = {
        @UniqueConstraint(columnNames = {"user_name", "reels_id"})
})
public class Like implements Serializable {

    @Id
    @Column(name = "like_id")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonBackReference
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "reels_id")
    private Highlights highlights;

    @Column(name = "user_name")
    private String userName;

    @Enumerated(EnumType.STRING)
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "reels_like_type", joinColumns = @JoinColumn(name = "like_id"))
    private List<LikeType> likeTypes;

    private Boolean status;

    @Column(name = "updated_at")
    private Long updatedAt;

    @Column(name = "created_at")
    private Long createdAt;
}