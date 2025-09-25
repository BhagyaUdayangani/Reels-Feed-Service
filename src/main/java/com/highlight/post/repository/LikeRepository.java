package com.highlight.post.repository;

import com.highlight.post.entity.cascaded_tables.Like;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

@Repository
public interface LikeRepository extends JpaRepository<Like, Long> {

    Optional<Like> findByHighlights_IdAndUserName(Long reelId, String userName);

    Page<Like> findByHighlights_IdAndStatusTrue(Long id, Pageable pageable);

    long countByHighlights_IdAndStatusTrue(Long id);

}
