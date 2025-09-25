package com.highlight.post.repository;

import com.highlight.post.entity.score_data.LikeWeight;
import com.highlight.post.entity.score_data.WeightKey;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface LikeWeightRepository extends MongoRepository<LikeWeight, WeightKey> {

    void deleteByUpdatedAtBefore(Long dateTime);
    List<LikeWeight> findByStatus(Boolean status);

}
