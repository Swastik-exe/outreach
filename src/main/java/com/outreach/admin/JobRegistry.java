package com.outreach.admin;

import com.outreach.auth.ExpiredAuthPurgeJob;
import com.outreach.billing.SubscriptionExpiryJob;
import com.outreach.notification.FollowUpJob;
import com.outreach.profile.GitHubRefreshJob;
import com.outreach.resume.StuckAnalysisJob;
import com.outreach.score.CohortStatsJob;
import com.outreach.score.ScoreJob;
import com.outreach.score.WeeklyDigestJob;
import com.outreach.tracker.inbound.DraftPurgeJob;
import lombok.Getter;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@Component
public class JobRegistry {

    @Getter
    public static final class JobDefinition {
        private final String name;
        private final String schedule;
        private final Runnable runnable;
        private final Duration interval;
        private final boolean catchUpEligible;
        private final String catchUpExclusionReason;
        private final boolean metaJob;

        private JobDefinition(String name, String schedule, Runnable runnable, Duration interval,
                              boolean catchUpEligible, String catchUpExclusionReason,
                              boolean metaJob) {
            this.name = name;
            this.schedule = schedule;
            this.runnable = runnable;
            this.interval = interval;
            this.catchUpEligible = catchUpEligible;
            this.catchUpExclusionReason = catchUpExclusionReason;
            this.metaJob = metaJob;
        }
    }

    private final Map<String, JobDefinition> jobs;
    private final ScheduledJobRunner jobRunner;

    public JobRegistry(ScoreJob scoreJob,
                      CohortStatsJob cohortStatsJob,
                      DraftPurgeJob draftPurgeJob,
                      SubscriptionExpiryJob subscriptionExpiryJob,
                      ExpiredAuthPurgeJob expiredAuthPurgeJob,
                      FollowUpJob followUpJob,
                      WeeklyDigestJob weeklyDigestJob,
                      AutomationRetentionJob retentionJob,
                      StuckAnalysisJob stuckAnalysisJob,
                      GitHubRefreshJob gitHubRefreshJob,
                      AutomationMissedRunJob missedRunJob,
                      AutomationRetrySweeper retrySweeper,
                      ScheduledJobRunner jobRunner) {
        this.jobRunner = jobRunner;
        Map<String, JobDefinition> registered = new LinkedHashMap<>();
        register(registered, "score-stale-recalc", "Daily 02:00 IST",
                scoreJob::recalculateStaleScores,
                Duration.ofDays(1), true, null, false);
        register(registered, "score-history-snapshot", "Daily 02:30 IST",
                scoreJob::snapshotDailyHistory,
                Duration.ofDays(1), true, null, false);
        register(registered, "cohort_stats_recompute", "Daily 02:30 IST",
                cohortStatsJob::run,
                Duration.ofDays(1), true, null, false);
        register(registered, "draft_ttl_purge", "Daily 02:30 IST",
                draftPurgeJob::run,
                Duration.ofDays(1), true, null, false);
        register(registered, "subscription_expiry_sweep", "Daily 03:15 IST",
                subscriptionExpiryJob::run,
                Duration.ofDays(1), true, null, false);
        register(registered, "expired_auth_purge", "Daily 03:45 IST",
                expiredAuthPurgeJob::run,
                Duration.ofDays(1), true, null, false);
        register(registered, "follow_up_reminder", "Daily 09:00 IST",
                followUpJob::run,
                Duration.ofDays(1), false,
                "A repeat can create duplicate notifications; deduplication currently depends on Redis TTL state.",
                false);
        register(registered, "weekly_digest", "Monday 07:00 IST",
                weeklyDigestJob::run,
                Duration.ofDays(7), false,
                "A repeat can create duplicate digest notifications because delivery has no per-user idempotency key.",
                false);
        register(registered, "automation_job_run_purge", "Daily 03:50 IST",
                retentionJob::purge,
                Duration.ofDays(1), true, null, false);
        register(registered, "stuck_resume_analysis_retry", "Every 15 minutes",
                stuckAnalysisJob::retryStuck,
                Duration.ofMinutes(15), false,
                "A repeat can invoke AI analysis again and there is no durable analysis idempotency key.",
                false);
        register(registered, "github_stale_refresh", "Sunday 04:00 IST",
                gitHubRefreshJob::refreshStaleProfiles,
                Duration.ofDays(7), true, null, false);
        register(registered, "automation_missed_run_detector", "Every 30 minutes",
                missedRunJob::detect,
                Duration.ofMinutes(30), false, "Meta-job; it must never catch itself up.", true);
        register(registered, "automation_retry_sweeper", "Every minute",
                retrySweeper::sweep,
                Duration.ofMinutes(1), false, "Meta-job; retries must not enqueue the sweeper.", true);
        jobs = Map.copyOf(registered);
    }

    public Optional<JobDefinition> find(String jobName) {
        return Optional.ofNullable(jobs.get(jobName));
    }

    public boolean run(String jobName, int attempt) {
        JobDefinition definition = jobs.get(jobName);
        if (definition == null) {
            return false;
        }
        return jobRunner.runRegistered(jobName, attempt, definition.getRunnable());
    }

    public Map<String, JobDefinition> all() {
        return jobs;
    }

    private static void register(Map<String, JobDefinition> jobs, String name,
                                 String schedule, Runnable runnable, Duration interval,
                                 boolean catchUpEligible, String exclusionReason,
                                 boolean metaJob) {
        JobDefinition previous = jobs.put(name, new JobDefinition(
                name, schedule, runnable, interval, catchUpEligible, exclusionReason, metaJob));
        if (previous != null) {
            throw new IllegalStateException("Duplicate scheduled job name: " + name);
        }
    }
}
