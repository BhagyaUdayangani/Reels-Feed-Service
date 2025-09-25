package com.highlight.post.repository;

import com.highlight.post.entity.score_data.Impression;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ImpressionRepository extends MongoRepository<Impression, Long> {

    void deleteByUpdatedAtBefore(Long dateTime);
    List<Impression> findByStatus(Boolean status);

}
