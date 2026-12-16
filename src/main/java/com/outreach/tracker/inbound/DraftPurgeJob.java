package com.outreach.tracker.inbound;

import com.outreach.admin.ScheduledJobRunner;
import com.outreach.admin.JobOutcomeAssertions;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;

@Slf4j
@Component
@RequiredArgsConstructor
public class DraftPurgeJob {

    private final InboundEmailDraftRepository draftRepo;
    private final ScheduledJobRunner jobRunner;
    private final JobOutcomeAssertions outcomeAssertions;

    @Value("${app.automation.inbound-draft-ttl:P14D}")
    private Duration draftTtl;

    @Scheduled(cron = "0 30 2 * * *", zone = "Asia/Kolkata")
    @SchedulerLock(name = "draft_ttl_purge",
                   lockAtLeastFor = "PT1M",
                   lockAtMostFor  = "PT10M")
    @Transactional
    public void run() {
        jobRunner.runWithAssertion("draft_ttl_purge", () -> {
            OffsetDateTime cutoff = jobRunner.currentRun().getStartedAt().minus(draftTtl);
            int deleted = draftRepo.deleteOlderThan(cutoff);
            log.info("DraftPurgeJob: deleted {} inbound drafts older than {}",
                    deleted, draftTtl);
        }, outcomeAssertions::assertOutcome);
    }
}
