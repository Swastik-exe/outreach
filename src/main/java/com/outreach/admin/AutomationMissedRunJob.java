package com.outreach.admin;

import lombok.RequiredArgsConstructor;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AutomationMissedRunJob {

    private final AutomationCatchUpService catchUpService;
    private final ScheduledJobRunner jobRunner;

    @Scheduled(cron = "0 */30 * * * *", zone = "Asia/Kolkata")
    @SchedulerLock(name = "automation_missed_run_detector",
            lockAtLeastFor = "PT5M", lockAtMostFor = "PT25M")
    public void detect() {
        jobRunner.run("automation_missed_run_detector", catchUpService::runStaleJobs);
    }
}
