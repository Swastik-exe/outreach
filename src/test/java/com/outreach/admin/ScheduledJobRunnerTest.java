package com.outreach.admin;

import com.outreach.auth.EmailNotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.env.Environment;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ScheduledJobRunnerTest {

    @Mock FailedJobTracker failedJobTracker;
    @Mock JobRunService jobRunService;
    @Mock EmailNotificationService emailNotificationService;
    @Mock Environment environment;

    @Test
    void recordsSuccessAndFailure() {
        ScheduledJobRunner runner = new ScheduledJobRunner(
                failedJobTracker, jobRunService, emailNotificationService, environment);
        JobRun run = new JobRun();
        run.setId(UUID.randomUUID());
        when(jobRunService.start("test-job", 1)).thenReturn(run);

        assertDoesNotThrow(() -> runner.run("test-job", () -> {}, 3));
        verify(jobRunService).finish(run.getId(), "SUCCESS", 3, null);
        verify(failedJobTracker).recordSuccess("test-job");

        assertDoesNotThrow(() -> runner.run("test-job",
                () -> { throw new IllegalStateException("failure"); }, null));
        verify(failedJobTracker).recordFailure("test-job");
        verify(jobRunService).scheduleRetry(run.getId(), 1, "failure");
    }

    @Test
    void deadLettersFailureAfterFourthAttempt() {
        ScheduledJobRunner runner = new ScheduledJobRunner(
                failedJobTracker, jobRunService, emailNotificationService, environment);
        JobRun run = new JobRun();
        run.setId(UUID.randomUUID());
        when(jobRunService.start("test-job", 4)).thenReturn(run);
        when(jobRunService.claimAlert("test-job")).thenReturn(true);

        assertDoesNotThrow(() -> runner.runRegistered("test-job", 4, () ->
                runner.run("test-job",
                        () -> { throw new IllegalStateException("final failure"); })));

        verify(jobRunService).deadLetter(run.getId(), "final failure");
        verify(jobRunService).claimAlert("test-job");
    }

    @Test
    void failedOutcomeAssertionIsRecordedAsFailure() {
        ScheduledJobRunner runner = new ScheduledJobRunner(
                failedJobTracker, jobRunService, emailNotificationService, environment);
        JobRun run = new JobRun();
        run.setId(UUID.randomUUID());
        when(jobRunService.start("asserted-job", 1)).thenReturn(run);

        assertDoesNotThrow(() -> runner.runWithAssertion("asserted-job",
                () -> {}, ignored -> "outcome assertion failed"));

        verify(jobRunService).scheduleRetry(run.getId(), 1, "outcome assertion failed");
        verify(failedJobTracker).recordFailure("asserted-job");
    }

    @Test
    void deadLetterAlertIsRateLimitedByPersistentClaim() {
        ScheduledJobRunner runner = new ScheduledJobRunner(
                failedJobTracker, jobRunService, emailNotificationService, environment);
        ReflectionTestUtils.setField(runner, "adminEmail", "admin@example.test");
        JobRun first = new JobRun();
        first.setId(UUID.randomUUID());
        JobRun second = new JobRun();
        second.setId(UUID.randomUUID());
        when(jobRunService.start("test-job", 4)).thenReturn(first, second);
        when(jobRunService.claimAlert("test-job")).thenReturn(true, false);

        runner.runRegistered("test-job", 4, () -> runner.run("test-job",
                () -> { throw new IllegalStateException("terminal"); }));
        runner.runRegistered("test-job", 4, () -> runner.run("test-job",
                () -> { throw new IllegalStateException("terminal"); }));

        verify(emailNotificationService).sendEmail(
                eq("admin@example.test"), anyString(), anyString());
    }

    @Test
    void heartbeatIsConsideredOnlyAfterSuccess() {
        ScheduledJobRunner runner = new ScheduledJobRunner(
                failedJobTracker, jobRunService, emailNotificationService, environment);
        JobRun success = new JobRun();
        success.setId(UUID.randomUUID());
        JobRun failure = new JobRun();
        failure.setId(UUID.randomUUID());
        when(jobRunService.start("success-job", 1)).thenReturn(success);
        when(jobRunService.start("failure-job", 1)).thenReturn(failure);
        when(environment.getProperty("app.alert.heartbeat-base-url", "")).thenReturn("");

        runner.run("success-job", () -> {});
        runner.run("failure-job", () -> {
            throw new IllegalStateException("expected");
        });

        verify(environment, times(1)).getProperty("app.alert.heartbeat-base-url", "");
    }

    @Test
    void lockedJobIsRecordedAsSkippedLocked() {
        ScheduledJobRunner runner = new ScheduledJobRunner(
                failedJobTracker, jobRunService, emailNotificationService, environment);

        boolean ran = runner.runRegistered("test-job", 2, () -> {});

        org.junit.jupiter.api.Assertions.assertFalse(ran);
        verify(jobRunService).recordSkippedLocked("test-job", 2);
    }
}
