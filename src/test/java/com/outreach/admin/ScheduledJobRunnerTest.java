package com.outreach.admin;

import com.outreach.auth.EmailNotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ScheduledJobRunnerTest {

    @Mock FailedJobTracker failedJobTracker;
    @Mock JobRunService jobRunService;
    @Mock EmailNotificationService emailNotificationService;

    @Test
    void recordsSuccessAndFailure() {
        ScheduledJobRunner runner = new ScheduledJobRunner(
                failedJobTracker, jobRunService, emailNotificationService);
        JobRun run = new JobRun();
        run.setId(java.util.UUID.randomUUID());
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
                failedJobTracker, jobRunService, emailNotificationService);
        JobRun run = new JobRun();
        run.setId(java.util.UUID.randomUUID());
        when(jobRunService.start("test-job", 4)).thenReturn(run);

        assertDoesNotThrow(() -> runner.run("test-job",
                () -> { throw new IllegalStateException("final failure"); }, null, 4));

        verify(jobRunService).deadLetter(run.getId());
    }
}
