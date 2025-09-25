package com.highlight.post.repository;

import com.highlight.post.entity.score_data.ReelScore;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ReelScoreRepository extends MongoRepository<ReelScore, Long> {

    void deleteByUpdatedAtBefore(Long dateTime);

}
