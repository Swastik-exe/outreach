package com.outreach.admin;

import lombok.RequiredArgsConstructor;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

@Component
@RequiredArgsConstructor
public class AutomationMissedRunJob {

    private final JobRunRepository jobRunRepository;
    private final ScheduledJobRunner jobRunner;

    private static final List<String> DAILY_JOBS = List.of(
            "score-stale-recalc",
            "score-history-snapshot",
            "cohort_stats_recompute",
            "draft_ttl_purge",
            "subscription_expiry_sweep",
            "expired_auth_purge",
            "follow_up_reminder");

    @Scheduled(cron = "0 */30 * * * *", zone = "Asia/Kolkata")
    @SchedulerLock(name = "automation_missed_run_detector",
            lockAtLeastFor = "PT5M", lockAtMostFor = "PT25M")
    public void detect() {
        jobRunner.run("automation_missed_run_detector", () -> {
            OffsetDateTime cutoff = OffsetDateTime.now(ZoneId.of("Asia/Kolkata"))
                    .minusHours(26);
            for (String jobName : DAILY_JOBS) {
                jobRunRepository.findTopByJobNameOrderByStartedAtDesc(jobName)
                        .ifPresentOrElse(latest -> {
                            if (latest.getStartedAt().isBefore(cutoff)
                                    && !"SKIPPED_LOCKED".equals(latest.getStatus())) {
                                throw new IllegalStateException(
                                        "Missed expected run: " + jobName);
                            }
                        }, () -> {
                            throw new IllegalStateException(
                                    "No recorded run: " + jobName);
                        });
            }
        });
    }
}
