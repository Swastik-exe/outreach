package com.outreach.admin;

import lombok.RequiredArgsConstructor;
import com.outreach.tracker.ApplicationRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
public class JobOutcomeAssertions {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    private final JdbcTemplate jdbcTemplate;
    private final ApplicationRepository applicationRepository;
    private final StringRedisTemplate redis;
    private final AutomationSettingsService automationSettingsService;

    @Value("${app.automation.inbound-draft-ttl:P14D}")
    private Duration inboundDraftTtl;

    @Value("${app.automation.job-run-retention:P90D}")
    private Duration jobRunRetention;

    @Value("${app.automation.stuck-resume-analysis-age:PT15M}")
    private Duration stuckResumeAnalysisAge;

    @org.springframework.lang.Nullable
    public String assertOutcome(JobRun run) {
        OffsetDateTime startedAt = run.getStartedAt();
        return switch (run.getJobName()) {
            case "score-stale-recalc" -> noRows(
                    "SELECT COUNT(*) FROM career_health_scores " +
                            "WHERE is_stale = TRUE AND " +
                            "(stale_at < ? OR (stale_at IS NULL AND " +
                            "(last_computed_at IS NULL OR last_computed_at < ?)))",
                    "stale scores older than the job start", startedAt, startedAt);
            case "score-history-snapshot" -> assertScoreHistoryToday(startedAt);
            case "cohort_stats_recompute" -> assertCohortStatsToday(startedAt);
            case "draft_ttl_purge" -> noRows(
                    "SELECT COUNT(*) FROM inbound_email_drafts WHERE created_at < ?",
                    "inbound drafts older than their TTL",
                    startedAt.minus(inboundDraftTtl));
            case "subscription_expiry_sweep" -> noRows(
                    "SELECT COUNT(*) FROM subscriptions " +
                            "WHERE status = 'active' AND period_end < ?",
                    "active subscriptions with an expired period end", startedAt);
            case "expired_auth_purge" -> assertExpiredAuthPurged(startedAt);
            case "follow_up_reminder" -> assertFollowUpsProcessed(startedAt);
            case "weekly_digest" -> assertWeeklyDigestMarker(startedAt);
            case "automation_job_run_purge" -> noRows(
                    "SELECT COUNT(*) FROM job_runs WHERE started_at < ?",
                    "job runs older than the retention period",
                    startedAt.minus(jobRunRetention));
            case "stuck_resume_analysis_retry" -> noRows(
                    "SELECT COUNT(*) FROM resumes " +
                            "WHERE LOWER(analysis_status) IN ('pending', 'failed') " +
                            "AND created_at < ?",
                    "stuck resume analyses without a retry or fallback",
                    startedAt.minus(stuckResumeAnalysisAge));
            default -> "No outcome assertion is defined for " + run.getJobName();
        };
    }

    @org.springframework.lang.Nullable
    public String assertGithubRefresh(int selected, int processed, int failures) {
        if (failures > 0) {
            return "GitHub refresh failures recorded: " + failures + " of " + selected;
        }
        if (processed != selected) {
            return "GitHub refresh processed " + processed + " of " + selected + " selected profiles";
        }
        return null;
    }

    @org.springframework.lang.Nullable
    private String assertScoreHistoryToday(OffsetDateTime startedAt) {
        LocalDate today = startedAt.atZoneSameInstant(IST).toLocalDate();
        Long missing = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM career_health_scores s
                JOIN users u ON u.id = s.user_id
                WHERE s.overall_score IS NOT NULL
                  AND COALESCE(u.is_suspended, FALSE) = FALSE
                  AND NOT EXISTS (
                      SELECT 1 FROM career_health_history h
                      WHERE h.user_id = s.user_id AND h.recorded_date = ?
                  )
                """, Long.class, today);
        return missing != null && missing > 0
                ? missing + " active scored users are missing today's IST history snapshot"
                : null;
    }

    @org.springframework.lang.Nullable
    private String assertCohortStatsToday(OffsetDateTime startedAt) {
        OffsetDateTime todayStart = startedAt.atZoneSameInstant(IST).toLocalDate()
                .atStartOfDay(IST).toOffsetDateTime();
        return noRows(
                "SELECT COUNT(*) FROM cohort_stats " +
                        "WHERE computed_at IS NULL OR computed_at < ?",
                "cohort stats not updated since 00:00 IST", todayStart);
    }

    @org.springframework.lang.Nullable
    private String assertExpiredAuthPurged(OffsetDateTime startedAt) {
        List<String> queries = List.of(
                "SELECT COUNT(*) FROM user_sessions WHERE expires_at < ?",
                "SELECT COUNT(*) FROM email_verification_tokens WHERE expires_at < ?",
                "SELECT COUNT(*) FROM password_reset_tokens WHERE expires_at < ?");
        for (String query : queries) {
            Long remaining = jdbcTemplate.queryForObject(query, Long.class, startedAt);
            if (remaining != null && remaining > 0) {
                return remaining + " expired auth artifacts remain from before the job start";
            }
        }
        return null;
    }

    @org.springframework.lang.Nullable
    private String assertFollowUpsProcessed(OffsetDateTime startedAt) {
        if (!automationSettingsService.isOutboundEnabled()) {
            return null;
        }
        for (var application : applicationRepository.findAllFollowUpsDue(startedAt)) {
            if (!Boolean.TRUE.equals(redis.hasKey("followup:reminded:" + application.getId()))) {
                return "Due follow-up remains unprocessed for application "
                        + application.getId();
            }
        }
        return null;
    }

    @org.springframework.lang.Nullable
    private String assertWeeklyDigestMarker(OffsetDateTime startedAt) {
        if (!automationSettingsService.isOutboundEnabled()) {
            return null;
        }
        LocalDate today = startedAt.atZoneSameInstant(IST).toLocalDate();
        LocalDate weekStart = today.minusDays(today.getDayOfWeek().getValue() - 1L);
        Long count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM automation_weekly_digest_markers WHERE week_start = ?",
                Long.class, weekStart);
        return count == null || count == 0
                ? "No weekly digest completion marker exists for this IST week"
                : null;
    }

    @org.springframework.lang.Nullable
    private String noRows(String query, String failure, Object... parameters) {
        Long count = jdbcTemplate.queryForObject(query, Long.class, parameters);
        return count != null && count > 0
                ? count + " " + failure
                : null;
    }
}
