package com.outreach.admin;

import lombok.RequiredArgsConstructor;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

@Component
@RequiredArgsConstructor
public class AutomationRetentionJob {

    private final JobRunRepository jobRunRepository;
    private final ScheduledJobRunner jobRunner;

    @Scheduled(cron = "0 50 3 * * *", zone = "Asia/Kolkata")
    @SchedulerLock(name = "automation_job_run_purge",
            lockAtLeastFor = "PT1M", lockAtMostFor = "PT10M")
    @Transactional
    public void purge() {
        jobRunner.run("automation_job_run_purge", () -> {
            int deleted = jobRunRepository.deleteOlderThan(
                    OffsetDateTime.now().minusDays(90));
        });
    }
}
