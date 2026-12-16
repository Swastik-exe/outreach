package com.outreach.admin;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Value;

import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class JobRunService {
    private final JobRunRepository jobRunRepository;
    private final AutomationJobAlertRepository alertRepository;
    private final Clock clock;

    @Value("${app.automation.retry.first-delay:PT1M}")
    private Duration firstRetryDelay;

    @Value("${app.automation.retry.second-delay:PT5M}")
    private Duration secondRetryDelay;

    @Value("${app.automation.retry.third-delay:PT15M}")
    private Duration thirdRetryDelay;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public JobRun start(String jobName, int attempt) {
        return jobRunRepository.save(JobRun.builder()
                .jobName(jobName)
                .startedAt(OffsetDateTime.now(clock))
                .status("RUNNING")
                .attempt(attempt)
                .build());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordSkippedLocked(String jobName, int attempt) {
        jobRunRepository.save(JobRun.builder()
                .jobName(jobName)
                .startedAt(OffsetDateTime.now(clock))
                .finishedAt(OffsetDateTime.now(clock))
                .status("SKIPPED_LOCKED")
                .attempt(attempt)
                .build());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void finish(UUID id, String status, Integer itemsProcessed, String errorSummary) {
        JobRun run = jobRunRepository.findById(id)
                .orElseThrow(() -> new IllegalStateException("Job run not found: " + id));
        run.setFinishedAt(OffsetDateTime.now(clock));
        run.setStatus(status);
        run.setItemsProcessed(itemsProcessed);
        run.setErrorSummary(errorSummary);
        jobRunRepository.save(run);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void scheduleRetry(UUID id, int attempt, String errorSummary) {
        JobRun run = jobRunRepository.findById(id)
                .orElseThrow(() -> new IllegalStateException("Job run not found: " + id));
        run.setFinishedAt(OffsetDateTime.now(clock));
        run.setStatus("FAILED");
        run.setErrorSummary(errorSummary);
        Duration delay = switch (attempt) {
            case 1 -> firstRetryDelay;
            case 2 -> secondRetryDelay;
            case 3 -> thirdRetryDelay;
            default -> throw new IllegalArgumentException(
                    "No retry delay defined for attempt " + attempt);
        };
        run.setNextAttemptAt(OffsetDateTime.now(clock).plus(delay));
        jobRunRepository.save(run);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean claimRetry(UUID id, OffsetDateTime now) {
        return jobRunRepository.claimRetry(id, now) == 1;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void releaseRetry(UUID id, String errorSummary) {
        JobRun run = jobRunRepository.findById(id)
                .orElseThrow(() -> new IllegalStateException("Job run not found: " + id));
        run.setStatus("FAILED");
        run.setErrorSummary(truncate(errorSummary));
        run.setNextAttemptAt(OffsetDateTime.now(clock).plus(firstRetryDelay));
        jobRunRepository.save(run);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markRetried(UUID id) {
        JobRun run = jobRunRepository.findById(id)
                .orElseThrow(() -> new IllegalStateException("Job run not found: " + id));
        run.setStatus("RETRIED");
        run.setNextAttemptAt(null);
        jobRunRepository.save(run);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void deadLetter(UUID id, String errorSummary) {
        JobRun run = jobRunRepository.findById(id)
                .orElseThrow(() -> new IllegalStateException("Job run not found: " + id));
        run.setStatus("DEAD_LETTER");
        run.setFinishedAt(OffsetDateTime.now(clock));
        run.setDeadLetteredAt(OffsetDateTime.now(clock));
        run.setNextAttemptAt(null);
        if (errorSummary != null) {
            run.setErrorSummary(errorSummary);
        }
        jobRunRepository.save(run);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean claimAlert(String jobName) {
        OffsetDateTime now = OffsetDateTime.now(clock);
        return alertRepository.claimAlert(jobName, now, now.minusHours(1)) == 1;
    }

    private static String truncate(String value) {
        if (value == null || value.length() <= 500) {
            return value;
        }
        return value.substring(0, 500);
    }
}
