package com.highlight.post.repository;

import com.highlight.post.entity.cascaded_tables.Share;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ShareRepository extends JpaRepository<Share, Long> {

    Page<Share> findByHighlights_IdAndStatusTrue(Long id, Pageable pageable);

    Boolean existsByHighlights_IdAndUserNameAndStatusTrue(Long postId, String authUserId);

}
