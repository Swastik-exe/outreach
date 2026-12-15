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
}
