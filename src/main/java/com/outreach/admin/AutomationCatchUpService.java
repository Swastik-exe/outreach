package com.outreach.admin;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;

import java.time.Duration;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class AutomationCatchUpService {

    private final ObjectProvider<JobRegistry> jobRegistryProvider;
    private final JobRunRepository jobRunRepository;
    private final Clock clock;

    @Value("${app.automation.missed-run-grace:PT30M}")
    private Duration missedRunGrace;

    public void runStaleJobs() {
        JobRegistry jobRegistry = jobRegistryProvider.getObject();
        OffsetDateTime now = OffsetDateTime.now(clock);
        for (JobRegistry.JobDefinition job : jobRegistry.all().values()) {
            if (job.isMetaJob() || !job.isCatchUpEligible()) {
                continue;
            }

            var latestRun = jobRunRepository
                    .findTopByJobNameOrderByStartedAtDesc(job.getName());
            if (latestRun.isPresent()
                    && List.of("FAILED", "RETRYING", "DEAD_LETTER")
                    .contains(latestRun.get().getStatus())) {
                continue;
            }

            OffsetDateTime cutoff = now.minus(job.getInterval())
                    .minus(missedRunGrace);
            var lastSuccess = jobRunRepository
                    .findTopByJobNameAndStatusOrderByStartedAtDesc(
                            job.getName(), "SUCCESS");
            if (lastSuccess.isPresent()
                    && !lastSuccess.get().getStartedAt().isBefore(cutoff)) {
                continue;
            }

            boolean ran = jobRegistry.run(job.getName(), 1);
            if (ran) {
                log.info("Catch-up dispatched job={}", job.getName());
            } else {
                log.info("Catch-up skipped because the job lock is held: {}",
                        job.getName());
            }
        }
    }
}
