package com.outreach.admin;

import lombok.RequiredArgsConstructor;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;

@Component
@RequiredArgsConstructor
public class AutomationRetentionJob {

    private final JobRunRepository jobRunRepository;
    private final ScheduledJobRunner jobRunner;
    private final JobOutcomeAssertions outcomeAssertions;

    @Value("${app.automation.job-run-retention:P90D}")
    private Duration jobRunRetention;

    @Scheduled(cron = "0 50 3 * * *", zone = "Asia/Kolkata")
    @SchedulerLock(name = "automation_job_run_purge",
            lockAtLeastFor = "PT1M", lockAtMostFor = "PT10M")
    @Transactional
    public void purge() {
        jobRunner.runWithAssertion("automation_job_run_purge", () -> {
            jobRunRepository.deleteOlderThan(
                    jobRunner.currentRun().getStartedAt().minus(jobRunRetention));
        }, outcomeAssertions::assertOutcome);
    }
}
