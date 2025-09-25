package com.highlight.post.repository;

import com.highlight.post.entity.score_data.ShareWeight;
import com.highlight.post.entity.score_data.WeightKey;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ShareWeightRepository extends MongoRepository<ShareWeight, WeightKey> {

    Optional<ShareWeight> findById_ReelIdAndId_UserName(Long reelId, String userName);
    void deleteByUpdatedAtBefore(Long dateTime);
    List<ShareWeight> findByStatus(Boolean status);

}
