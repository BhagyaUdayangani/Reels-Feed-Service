package com.highlight.post.entity.cascaded_tables;


import com.fasterxml.jackson.annotation.JsonBackReference;
import com.highlight.post.entity.Highlights;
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
@Table(name = "reels_shares", indexes = {
        @Index(name = "idx_user_name", columnList = "user_name"),
        @Index(name = "idx_reels_id", columnList = "reels_id")
})
public class Share implements Serializable {

    @Id
    @Column(name = "share_id")
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @JsonBackReference
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "reels_id")
    private Highlights highlights;
    @Column(name = "user_name")
    private String userName;
    @Column(name = "caption")
    private String caption;
    private Boolean status;
    @Column(name = "updated_at")
    private Long updatedAt;
    @Column(name = "created_at")
    private Long createdAt;

}
