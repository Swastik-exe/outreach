package com.outreach.admin;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class JobRunService {
    private final JobRunRepository jobRunRepository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public JobRun start(String jobName, int attempt) {
        return jobRunRepository.save(JobRun.builder()
                .jobName(jobName)
                .startedAt(OffsetDateTime.now())
                .status("RUNNING")
                .attempt(attempt)
                .build());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void finish(UUID id, String status, Integer itemsProcessed, String errorSummary) {
        jobRunRepository.findById(id).ifPresent(run -> {
            run.setFinishedAt(OffsetDateTime.now());
            run.setStatus(status);
            run.setItemsProcessed(itemsProcessed);
            run.setErrorSummary(errorSummary);
            jobRunRepository.save(run);
        });
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void scheduleRetry(UUID id, int attempt, String errorSummary) {
        jobRunRepository.findById(id).ifPresent(run -> {
            run.setFinishedAt(OffsetDateTime.now());
            run.setStatus("FAILED");
            run.setErrorSummary(errorSummary);
            long delayMinutes = switch (attempt) {
                case 1 -> 1L;
                case 2 -> 5L;
                default -> 15L;
            };
            run.setNextAttemptAt(OffsetDateTime.now().plusMinutes(delayMinutes));
            jobRunRepository.save(run);
        });
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean claimRetry(UUID id, OffsetDateTime now) {
        return jobRunRepository.claimRetry(id, now) == 1;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void deadLetter(UUID id) {
        jobRunRepository.findById(id).ifPresent(run -> {
            run.setStatus("DEAD_LETTER");
            run.setDeadLetteredAt(OffsetDateTime.now());
            run.setNextAttemptAt(null);
            jobRunRepository.save(run);
        });
    }
}
