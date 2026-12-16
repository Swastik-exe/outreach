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
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class JobRegistryTest {

    @Test
    void startupRegistryContainsEveryScheduledJobAndMarksNonIdempotentJobs() {
        JobRegistry registry = fixture(mock(ScheduledJobRunner.class)).registry();

        assertEquals(13, registry.all().size());
        assertTrue(registry.find("automation_missed_run_detector").orElseThrow().isMetaJob());
        assertTrue(registry.find("automation_retry_sweeper").orElseThrow().isMetaJob());
        assertFalse(registry.find("weekly_digest").orElseThrow().isCatchUpEligible());
        assertTrue(registry.find("weekly_digest").orElseThrow()
                .getCatchUpExclusionReason().contains("duplicate"));
        assertFalse(registry.find("stuck_resume_analysis_retry").orElseThrow()
                .isCatchUpEligible());
    }

    @Test
    void retryAfterRestartResolvesFailedDatabaseRunFromNewRegistry() {
        ScheduledJobRunner runner = mock(ScheduledJobRunner.class);
        doAnswer(invocation -> {
            ((Runnable) invocation.getArgument(2)).run();
            return true;
        }).when(runner).runRegistered(anyString(), anyInt(), any(Runnable.class));

        fixture(runner);
        Fixture restarted = fixture(runner);
        UUID failedId = UUID.randomUUID();
        OffsetDateTime now = OffsetDateTime.of(2026, 1, 5, 0, 0, 0, 0, ZoneOffset.UTC);
        JobRun persistedFailure = JobRun.builder()
                .id(failedId)
                .jobName("score-stale-recalc")
                .status("FAILED")
                .attempt(1)
                .nextAttemptAt(now.minusMinutes(1))
                .build();
        JobRunRepository repository = mock(JobRunRepository.class);
        JobRunService runService = mock(JobRunService.class);
        when(repository.findByStatusAndAttemptLessThanAndNextAttemptAtLessThanEqual(
                "FAILED", 4, now)).thenReturn(List.of(persistedFailure));
        when(runService.claimRetry(failedId, now)).thenReturn(true);
        ObjectProvider<JobRegistry> registryProvider = mock(ObjectProvider.class);
        when(registryProvider.getObject()).thenReturn(restarted.registry());
        doAnswer(invocation -> {
            ((Runnable) invocation.getArgument(1)).run();
            return null;
        }).when(runner).run(eq("automation_retry_sweeper"), any(Runnable.class));

        AutomationRetrySweeper sweeper = new AutomationRetrySweeper(
                repository, runService, runner, registryProvider, Clock.fixed(
                now.toInstant(), ZoneOffset.UTC));
        sweeper.sweep();

        verify(restarted.scoreJob()).recalculateStaleScores();
        verify(runService).markRetried(failedId);
        verify(runner).runRegistered(eq("score-stale-recalc"), eq(2), any(Runnable.class));
    }

    @Test
    void catchUpRunsOnlyStaleEligibleJobsAndNeverMetaJobs() {
        ScheduledJobRunner runner = mock(ScheduledJobRunner.class);
        doAnswer(invocation -> {
            ((Runnable) invocation.getArgument(2)).run();
            return true;
        }).when(runner).runRegistered(anyString(), anyInt(), any(Runnable.class));
        Fixture fixture = fixture(runner);
        JobRunRepository repository = mock(JobRunRepository.class);
        OffsetDateTime now = OffsetDateTime.of(2026, 1, 5, 0, 0, 0, 0, ZoneOffset.UTC);
        JobRun staleSuccess = JobRun.builder()
                .jobName("score-stale-recalc")
                .startedAt(now.minusDays(2))
                .status("SUCCESS")
                .build();
        JobRun recentSuccess = JobRun.builder()
                .startedAt(now.minusMinutes(1))
                .status("SUCCESS")
                .build();
        when(repository.findTopByJobNameOrderByStartedAtDesc(anyString()))
                .thenAnswer(invocation -> "score-stale-recalc".equals(invocation.getArgument(0))
                        ? Optional.of(staleSuccess) : Optional.of(recentSuccess));
        when(repository.findTopByJobNameAndStatusOrderByStartedAtDesc(
                anyString(), eq("SUCCESS")))
                .thenAnswer(invocation -> "score-stale-recalc".equals(invocation.getArgument(0))
                        ? Optional.of(staleSuccess) : Optional.of(recentSuccess));
        ObjectProvider<JobRegistry> provider = mock(ObjectProvider.class);
        when(provider.getObject()).thenReturn(fixture.registry());

        AutomationCatchUpService catchUpService = new AutomationCatchUpService(
                provider, repository, Clock.fixed(now.toInstant(), ZoneOffset.UTC));
        org.springframework.test.util.ReflectionTestUtils.setField(
                catchUpService, "missedRunGrace", java.time.Duration.ofMinutes(30));

        catchUpService.runStaleJobs();

        verify(runner).runRegistered(
                eq("score-stale-recalc"), eq(1), any(Runnable.class));
        verify(runner, never()).runRegistered(
                eq("automation_missed_run_detector"), anyInt(), any(Runnable.class));
        verify(runner, never()).runRegistered(
                eq("automation_retry_sweeper"), anyInt(), any(Runnable.class));
    }

    @Test
    void startupEventDelegatesToCatchUpService() {
        AutomationCatchUpService catchUpService = mock(AutomationCatchUpService.class);

        new AutomationStartupCatchUp(catchUpService).onApplicationReady();

        verify(catchUpService).runStaleJobs();
    }

    private static Fixture fixture(ScheduledJobRunner runner) {
        ScoreJob scoreJob = mock(ScoreJob.class);
        JobRegistry registry = new JobRegistry(
                scoreJob,
                mock(CohortStatsJob.class),
                mock(DraftPurgeJob.class),
                mock(SubscriptionExpiryJob.class),
                mock(ExpiredAuthPurgeJob.class),
                mock(FollowUpJob.class),
                mock(WeeklyDigestJob.class),
                mock(AutomationRetentionJob.class),
                mock(StuckAnalysisJob.class),
                mock(GitHubRefreshJob.class),
                mock(AutomationMissedRunJob.class),
                mock(AutomationRetrySweeper.class),
                runner);
        return new Fixture(registry, scoreJob);
    }

    private record Fixture(JobRegistry registry, ScoreJob scoreJob) {}
}
