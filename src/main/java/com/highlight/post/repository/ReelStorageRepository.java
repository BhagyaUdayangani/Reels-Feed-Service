package com.highlight.post.repository;

import com.highlight.post.entity.redis.HighlightStorage;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ReelStorageRepository extends CrudRepository<HighlightStorage,String> {

    Optional<HighlightStorage> findByAuthUserId(String authUserId);

}
