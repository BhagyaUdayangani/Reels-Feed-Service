package com.highlight.post.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
@Entity
@Table(name = "shedlock")
public class ShedLock {

    @Id
    @Column(name = "name", length = 40, nullable = false)
    private String name;

    @Column(name = "lock_until", columnDefinition = "TIMESTAMP(3)")
    private LocalDateTime lockUntil;

    @Column(name = "locked_at", columnDefinition = "TIMESTAMP(3)")
    private LocalDateTime lockedAt;

    @Column(name = "locked_by", length = 100)
    private String lockedBy;

}
