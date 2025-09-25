package com.highlight.post.repository;

import com.highlight.post.entity.Highlights;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ReelsRepository extends JpaRepository<Highlights,Long> {

    List<Highlights> findByAuthUserIdAndReferencePostIsNullAndStatusAndFlaggedFalse(String authUserId, Boolean status);

    List<Highlights> findByAuthUserIdAndStatusAndFlaggedFalse(String authUserId, Boolean status);

    @Query("SELECT COUNT(h) FROM Highlights h WHERE h.authUserId = :authUserId AND h.referencePost IS NULL AND h.status = :status AND h.flagged = false")
    Long countByAuthUserIdAndReferenceReelIsNullAndStatus(@Param("authUserId") String authUserId, @Param("status") Boolean status);

    long countByCreatedAtBetweenAndStatusEqualsAndReferencePostIsNullAndFlaggedFalse(long startEpoch, long endEpoch, boolean status);

    long countByStatusEqualsAndReferencePostIsNullAndFlaggedFalse(boolean status);

    List<Highlights> findAllByIdInAndStatusAndReferencePostIsNullAndFlaggedFalse(List<Long> ids, Boolean status);

    Optional<Highlights> findByAuthUserIdAndIdAndFlaggedFalse(String authUserId, Long id);

    List<Highlights> findByIdInAndStatusTrueAndFlaggedFalse(List<Long> ids);

    long countByStatusTrueAndCreatedAtBetweenAndAuthUserIdAndFlaggedFalse(long startEpoch, long endEpoch, String authUserId);

    long countByStatusTrueAndAuthUserIdAndFlaggedFalse(String authUserId);

    List<Highlights> findByAuthUserId(String authUserId);

}
