package com.highlight.post.schedule;

import com.highlight.post.annotation.TrackExecutionTime;
import com.highlight.post.service.impl.ReelAnalyticsService;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import reactor.core.scheduler.Schedulers;

@Slf4j
@Component
public class DailyTask {

    @Value("${data.removal.analytics.days}")
    private Integer daysToRemoveData;

    @Value("${data.removal.analytics.data.days}")
    private Integer daysToRemoveAnalyticsDataDays;

    @Value("${post-score.master-table.score-greater-than}")
    private Double scoreGreaterThan;

    @Value("${block.post.score.limit}")
    private Double blockPostScoreLimit;

    private final DailyTaskService dailyTaskService;
    private final ReelAnalyticsService reelAnalyticsService;

    public DailyTask(DailyTaskService dailyTaskService, ReelAnalyticsService reelAnalyticsService) {
        this.dailyTaskService = dailyTaskService;
        this.reelAnalyticsService = reelAnalyticsService;
    }

    @TrackExecutionTime
    @Scheduled(cron = "${scheduling.cron.removal.analytics.data}")
    @SchedulerLock(name = "removeOldDataTask", lockAtLeastFor = "5m", lockAtMostFor = "8m")
    public void removeOldData() {
        log.info("LOG:: Executing removeOldData according to cron schedule");
        dailyTaskService.removeDataOlderThanSevenDays(daysToRemoveData);
    }

    @TrackExecutionTime
    @Scheduled(cron = "${scheduling.cron.process.analytics.data}")
    @SchedulerLock(name = "processAnalyticsDataTask", lockAtLeastFor = "5m", lockAtMostFor = "8m")
    public void processAnalyticsData() {
        log.info("LOG:: Executing processAnalyticsData according to cron schedule");

        // Subscribe to the Mono to ensure it runs
        reelAnalyticsService.calculateAndStoreScores(scoreGreaterThan)
                .doOnSuccess(unused -> log.info("LOG:: Successfully processed analytics data"))
                .doOnError(error -> log.error("LOG:: Error occurred while processing analytics data", error))
                .subscribeOn(Schedulers.boundedElastic()) // Use bounded elastic scheduler if the task is I/O bound
                .subscribe();
    }

    @TrackExecutionTime
    @Scheduled(cron = "${scheduling.cron.removal.analytics.master.data}")
    @SchedulerLock(name = "removeAnalyticsDataTask", lockAtLeastFor = "5m", lockAtMostFor = "8m")
    public void removeAnalyticsData() {
        log.info("LOG:: Executing removeAnalyticsData according to cron schedule");
        dailyTaskService.removeAnalyticsData(daysToRemoveAnalyticsDataDays);
    }

    @TrackExecutionTime
    @Scheduled(cron = "${scheduling.cron.block.post}")
    @SchedulerLock(name = "scheduleForBlockPostsTask", lockAtLeastFor = "5m", lockAtMostFor = "8m")
    public void scheduleForBlockPosts() {
        log.info("LOG:: Executing scheduleForBlockPosts according to cron schedule");
        dailyTaskService.scheduleForBlockPosts(blockPostScoreLimit);
    }

    @TrackExecutionTime
    @Scheduled(cron = "${scheduling.cron.block.post}")
    @SchedulerLock(name = "scheduleForBlockCommentsTask", lockAtLeastFor = "5m", lockAtMostFor = "8m")
    public void scheduleForBlockComments() {
        log.info("LOG:: Executing scheduleForBlockComments according to cron schedule");
        dailyTaskService.scheduleForBlockComments(blockPostScoreLimit);
    }

}
