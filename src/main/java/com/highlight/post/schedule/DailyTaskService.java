package com.highlight.post.schedule;

import com.highlight.post.entity.cascaded_tables.Comment;
import com.highlight.post.entity.Highlights;
import com.highlight.post.entity.score_data.Impression;
import com.highlight.post.enums.ActionType;
import com.highlight.post.enums.ContentType;
import com.highlight.post.enums.notification.PushNotificationType;
import com.highlight.post.repository.*;
import com.highlight.post.service.AdminService;
import com.highlight.post.service.NotificationService;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.*;
import java.util.stream.Collectors;

import static com.highlight.post.util.DateTimeUtility.getCurrentTimeInSec;
import static com.highlight.post.util.DateTimeUtility.getEpochSecondsMinusDays;

@Slf4j
@Service
@AllArgsConstructor
public class DailyTaskService {

    private final LikeWeightRepository likeWeightRepository;
    private final ShareWeightRepository shareWeightRepository;
    private final ImpressionRepository impressionRepository;
    private final ReelScoreRepository reelScoreRepository;
    private final ActionRepository actionRepository;
    private final ReelsRepository reelsRepository;
    private final AdminService adminService;
    private final NotificationService notificationService;
    private final CommentRepository commentRepository;

    void removeDataOlderThanSevenDays(Integer daysToRemoveData) {
        long epochSecondsMinusDays = getEpochSecondsMinusDays(daysToRemoveData);
        likeWeightRepository.deleteByUpdatedAtBefore(epochSecondsMinusDays);
        shareWeightRepository.deleteByUpdatedAtBefore(epochSecondsMinusDays);
        impressionRepository.deleteByUpdatedAtBefore(epochSecondsMinusDays);
    }

    void removeAnalyticsData(Integer daysToRemoveAnalyticsDataDays) {
        long epochSecondsMinusDays = getEpochSecondsMinusDays(daysToRemoveAnalyticsDataDays);
        reelScoreRepository.deleteByUpdatedAtBefore(epochSecondsMinusDays);
    }

    void scheduleForBlockPosts(Double blockPostScoreLimit) {
        List<Object[]> groupedByReelsIdWhereActionTypeIsReport = actionRepository.findGroupedByReelsIdWhereActionTypeIsReport();

        if (groupedByReelsIdWhereActionTypeIsReport.isEmpty()) {
            return;
        }

        Map<Long, Long> reelReportCounts = groupedByReelsIdWhereActionTypeIsReport.stream()
                .collect(Collectors.toMap(obj -> (Long) obj[0], obj -> (Long) obj[1]));

        List<Long> reelIds = new ArrayList<>(reelReportCounts.keySet());
        List<Impression> impressions = impressionRepository.findAll();

        Map<Long, Long> reelImpressionsMap = impressions.stream()
                .filter(impression -> reelIds.contains(impression.getReelId()))
                .collect(Collectors.toMap(
                        Impression::getReelId,
                        impression -> 1L,
                        Long::sum
                ));

        List<Long> blockPostIds = reelReportCounts.entrySet().parallelStream()
                .filter(entry -> {
                    Long reelId = entry.getKey();
                    Long reportCount = entry.getValue();
                    Long impressionCount = reelImpressionsMap.getOrDefault(reelId, 0L);

                    return checkBlockCondition(blockPostScoreLimit, reportCount, impressionCount);
                })
                .map(Map.Entry::getKey)
                .toList();

        if (!blockPostIds.isEmpty()) {
            flaggedReelsFromDB(blockPostIds);
        }
    }

    public void flaggedReelsFromDB(List<Long> ids) {
        List<Highlights> highlights = reelsRepository.findAllById(ids);

        for (Highlights highlights1 : highlights) {
            highlights1.setFlagged(true);
            highlights1.setUpdatedAt(getCurrentTimeInSec());

            // Send notification asynchronously
            Mono.fromRunnable(() -> notificationService.sendShareNotification(PushNotificationType.REPORT,
                            highlights1.getAuthUserId(), "Schedule" ,highlights1.getId(),""))
                    .subscribeOn(Schedulers.boundedElastic()) // Ensures background execution on a different thread
                    .subscribe();
            adminService.createReportDtoForReels(highlights1);
        }

        // Convert the list back to a list (if needed)
        highlights = new ArrayList<>(highlights);
        reelsRepository.saveAll(highlights);
    }

    void scheduleForBlockComments(Double blockPostScoreLimit) {
        List<Comment> comments = commentRepository.findByStatusAndActions(true, ActionType.REPORT);

        if (!comments.isEmpty()) {

            List<String> blockPostIds = comments.stream()
                    .filter(comment -> {
                        long reportCount = comment.getActions().stream().filter(action ->
                                action.getActionType() == ActionType.REPORT && action.getStatus()).count();
                        Long impressionCount = commentRepository.countByPostIdAndStatus(comment.getPostId(), true);

                        return checkBlockCondition(blockPostScoreLimit, reportCount, impressionCount);
                    })
                    .map(Comment::getId)
                    .toList();

            if (!blockPostIds.isEmpty()) {
                deleteCommentsFromDB(blockPostIds);
            }
        }
    }

    private boolean checkBlockCondition(Double blockPostScoreLimit, double reportCount, Long impressionCount) {
        if (impressionCount > 0) {
            double blockedPercentage = (reportCount / impressionCount) * 200;

            if (impressionCount <= 100) {
                return blockedPercentage >= blockPostScoreLimit;
            } else if (impressionCount <= 500) {
                return blockedPercentage >= blockPostScoreLimit - 10;
            } else if (impressionCount <= 1000) {
                return blockedPercentage >= blockPostScoreLimit - 20;
            } else if (impressionCount <= 5000) {
                return blockedPercentage >= blockPostScoreLimit - 30;
            } else {
                return blockedPercentage >= blockPostScoreLimit - 40;
            }

        }
        return false;
    }

    public void deleteCommentsFromDB(List<String> ids) {
        List<Comment> comments = commentRepository.findAllById(ids);

        for (Comment comment : comments) {
            comment.setFlagged(true);
            comment.setUpdatedAt(getCurrentTimeInSec());

//            Mono.fromRunnable(() -> notificationService.sendNotification(PushNotificationType.REPORT,
//                            comment.getAuthUserId(), "", ContentType.COMMENT_REEL,"",comment.getPostId()))
//                    .subscribeOn(Schedulers.boundedElastic()) // Ensures background execution on a different thread
//                    .subscribe();
        }

        // Convert the list back to a list (if needed)
        comments = new ArrayList<>(comments);
        commentRepository.saveAll(comments);
    }

}
