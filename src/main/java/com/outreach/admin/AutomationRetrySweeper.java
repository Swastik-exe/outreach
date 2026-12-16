package com.outreach.admin;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class AutomationRetrySweeper {

    private final JobRunRepository jobRunRepository;
    private final JobRunService jobRunService;
    private final ScheduledJobRunner jobRunner;
    private final ObjectProvider<JobRegistry> jobRegistryProvider;
    private final Clock clock;

    @Scheduled(cron = "0 * * * * *", zone = "Asia/Kolkata")
    @SchedulerLock(name = "automation_retry_sweeper",
            lockAtLeastFor = "PT20S", lockAtMostFor = "PT50S")
    public void sweep() {
        jobRunner.run("automation_retry_sweeper", () -> {
            JobRegistry jobRegistry = jobRegistryProvider.getObject();
            OffsetDateTime now = OffsetDateTime.now(clock);
            List<JobRun> ready = jobRunRepository
                    .findByStatusAndAttemptLessThanAndNextAttemptAtLessThanEqual(
                            "FAILED", 4, now);
            int retried = 0;
            for (JobRun run : ready) {
                if ("automation_retry_sweeper".equals(run.getJobName())
                        || "automation_missed_run_detector".equals(run.getJobName())) {
                    continue;
                }
                if (!jobRunService.claimRetry(run.getId(), now)) {
                    continue;
                }
                if (jobRegistry.find(run.getJobName()).isEmpty()) {
                    String summary = "No registered job for " + run.getJobName();
                    log.error("Automation retry cannot resolve job={}", run.getJobName());
                    jobRunner.deadLetter(run.getId(), run.getJobName(), summary);
                    retried++;
                    continue;
                }
                try {
                    if (jobRegistry.run(run.getJobName(), run.getAttempt() + 1)) {
                        jobRunService.markRetried(run.getId());
                        log.info("Automation retry reran job={} attempt={}",
                                run.getJobName(), run.getAttempt() + 1);
                        retried++;
                    } else {
                        jobRunService.releaseRetry(run.getId(),
                                "Retry deferred because the job lock is held");
                    }
                } catch (RuntimeException e) {
                    String summary = e.getMessage() == null
                            ? "Retry invocation failed" : e.getMessage();
                    jobRunService.releaseRetry(run.getId(), summary);
                    log.error("Automation retry invocation failed for job={}",
                            run.getJobName(), e);
                }
            }
            log.info("Automation retry sweeper due={}", retried);
        });
    }
}
