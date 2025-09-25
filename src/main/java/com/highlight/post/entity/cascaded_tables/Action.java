package com.highlight.post.entity.cascaded_tables;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.highlight.post.entity.Highlights;
import com.highlight.post.enums.ActionType;
import jakarta.persistence.*;
import lombok.*;

import java.io.Serializable;

@Getter
@Setter
@Builder
@ToString
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "reels_actions", indexes = {
        @Index(name = "idx_user_name", columnList = "user_name"),
        @Index(name = "idx_reels_id", columnList = "reels_id")
})
public class Action implements Serializable {

    @Id
    @Column(name = "action_id")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @JsonBackReference
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "reels_id")
    private Highlights highlights;
    @Column(name = "user_name", nullable = false)
    private String userName;
    @Column(name = "action_type", nullable = false)
    @Enumerated(EnumType.STRING)
    private ActionType actionType;
    @Column(name = "report_description")
    private String reportDescription;
    private Boolean status;
    @Column(name = "updated_at", nullable = false)
    private Long updatedAt;
    @Column(name = "created_at", nullable = false)
    private Long createdAt;

}