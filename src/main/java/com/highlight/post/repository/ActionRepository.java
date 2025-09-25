package com.highlight.post.repository;

import com.highlight.post.entity.cascaded_tables.Action;
import com.highlight.post.entity.Highlights;
import com.highlight.post.enums.ActionType;
import io.lettuce.core.dynamic.annotation.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ActionRepository extends JpaRepository<Action, Long> {
    Optional<Action> findByHighlightsAndUserNameAndActionType(Highlights reel, String userName, ActionType actionType);

    @Query("SELECT a.highlights.id as reelsId, COUNT(a) as actionCount " +
            "FROM Action a " +
            "WHERE a.actionType = com.highlight.post.enums.ActionType.REPORT " +
            "AND a.status = true " +
            "AND a.highlights.status = true " +
            "AND a.highlights.flagged = false " +
            "GROUP BY a.highlights.id")
    List<Object[]> findGroupedByReelsIdWhereActionTypeIsReport();

    @Query("SELECT a " +
            "FROM Action a " +
            "WHERE a.actionType = com.highlight.post.enums.ActionType.HIDE " +
            "AND a.status = true " +
            "AND a.userName = :userName " +
            "AND a.highlights.id IN :highlightsId")
    List<Action> findHiddenActionsByHighlightsIdsAndUserName(List<Long> highlightsId, String userName);

    Page<Action> findByUserNameAndActionType(String userName, ActionType actionType, Pageable pageable);

    @Query("SELECT a.highlights.authUserId, COUNT(DISTINCT a.highlights.id) FROM Action a " +
            "WHERE a.actionType = :actionType " +
            "AND a.status = true " +
            "GROUP BY a.highlights.authUserId")
    List<Object[]> countHighlightsByAuthUserId(@Param("actionType") ActionType actionType);

    List<Action> findByUserNameAndActionType(String userName, ActionType actionType);
}
