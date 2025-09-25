package com.highlight.post.repository;

import com.highlight.post.entity.cascaded_tables.Comment;
import com.highlight.post.enums.ActionType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.Aggregation;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CommentRepository extends MongoRepository<Comment, String> {

    @Query("{'postId': ?0, 'status': ?1, 'actions': { $not: { $elemMatch: { 'actionType': 'HIDE', 'status': true, 'authUserId': ?2 } } } }")
    Page<Comment> findByPostIdAndStatus(Long reelId, Boolean status, String authUserId,Pageable pageable);

    @Query("{'postId': { $in: ?0 }, 'status': ?1, 'actions': { $not: { $elemMatch: { 'actionType': 'HIDE', 'status': true, 'authUserId': ?2 } } } }")
    List<Comment> findByPostIdsAndStatus(List<Long> predictionIds, Boolean status, String authUserId);

    @Query("{'postId': ?0, 'status': ?1, 'actions': { $not: { $elemMatch: { 'actionType': 'HIDE', 'status': true, 'authUserId': ?2 } } } }")
    List<Comment> findByComments(Long reelId, Boolean status, String authUserId);

    @Aggregation(pipeline = {
            "{ '$match': { 'postId': ?0, 'status': ?1 } }",
            "{ '$match': { 'actions': { '$not': { '$elemMatch': { 'actionType': 'HIDE', 'status': true, 'authUserId': ?2} } } } }",
            "{ '$count': 'total' }"
    })
    Long countByPostIdAndStatus(Long postId, Boolean status, String authUserId);

    Long countByPostIdAndStatusTrue(Long postId);

    Optional<Comment> findByIdAndAuthUserId(String id, String authUserId);

    @Query("{'status': ?0, 'actions': { $elemMatch: { 'actionType': ?1, 'status': true} } }")
    List<Comment> findByStatusAndActions(Boolean status, ActionType actionType);

    @Aggregation(pipeline = {
            "{ '$match': { 'postId': ?0, 'status': ?1 } }",
            "{ '$count': 'total' }"
    })
    Long countByPostIdAndStatus(Long postId, Boolean status);

    Boolean existsByPostIdAndAuthUserIdAndStatusTrue(Long postId, String authUserId);

}
