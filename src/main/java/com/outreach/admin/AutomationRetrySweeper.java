package com.outreach.admin;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class AutomationRetrySweeper {

    private final JobRunRepository jobRunRepository;
    private final JobRunService jobRunService;
    private final ScheduledJobRunner jobRunner;

    @Scheduled(cron = "0 * * * * *", zone = "Asia/Kolkata")
    @SchedulerLock(name = "automation_retry_sweeper",
            lockAtLeastFor = "PT20S", lockAtMostFor = "PT50S")
    public void sweep() {
        jobRunner.run("automation_retry_sweeper", () -> {
            List<JobRun> ready = jobRunRepository
                    .findByStatusAndAttemptLessThanAndNextAttemptAtLessThanEqual(
                            "FAILED", 5, OffsetDateTime.now());
            int retried = 0;
            for (JobRun run : ready) {
                if ("automation_retry_sweeper".equals(run.getJobName())
                        || "automation_missed_run_detector".equals(run.getJobName())) {
                    continue;
                }
                if (run.getAttempt() >= 4) {
                    jobRunService.deadLetter(run.getId());
                    retried++;
                    continue;
                }
                if (!jobRunner.hasRegisteredTask(run.getJobName())) {
                    log.warn("Automation retry has no registered task for job={}", run.getJobName());
                    continue;
                }
                if (!jobRunService.claimRetry(run.getId(), OffsetDateTime.now())) {
                    continue;
                }
                if (jobRunner.rerun(run.getJobName(), run.getAttempt() + 1)) {
                    log.info("Automation retry reran job={} attempt={}",
                            run.getJobName(), run.getAttempt() + 1);
                    retried++;
                }
            }
            log.info("Automation retry sweeper due={}", retried);
        });
    }
}
