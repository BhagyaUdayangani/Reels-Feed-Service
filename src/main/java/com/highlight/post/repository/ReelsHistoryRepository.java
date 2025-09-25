package com.highlight.post.repository;

import com.highlight.post.entity.redis.ReelsHistory;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ReelsHistoryRepository extends CrudRepository<ReelsHistory, String> {

}
