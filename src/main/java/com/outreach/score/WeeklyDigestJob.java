package com.outreach.score;

import com.outreach.admin.ScheduledJobRunner;
import com.outreach.admin.AutomationSettingsService;
import com.outreach.admin.JobOutcomeAssertions;
import com.outreach.admin.JobRun;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.ZoneId;
/**
 * Monday 07:00 IST — weekly digest for all eligible users, batched in chunks of 50.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WeeklyDigestJob {

    private final WeeklyDigestService weeklyDigestService;
    private final ScheduledJobRunner jobRunner;
    private final AutomationSettingsService automationSettingsService;
    private final JobOutcomeAssertions outcomeAssertions;
    private final WeeklyDigestMarkerRepository markerRepository;
    private final Clock clock;

    @Scheduled(cron = "0 0 7 * * MON", zone = "Asia/Kolkata")
    @SchedulerLock(name = "weekly_digest",
                   lockAtLeastFor = "PT10M",
                   lockAtMostFor = "PT2H")
    public void run() {
        jobRunner.runWithAssertion("weekly_digest", () -> {
            if (!automationSettingsService.isOutboundEnabled()) {
                log.info("[WeeklyDigestJob] Outbound automation disabled");
                return;
            }
            log.info("[WeeklyDigestJob] Starting weekly digest (Monday 07:00 IST)");
            WeeklyDigestService.DigestRunResult result = weeklyDigestService.runWeeklyDigest();
            JobRun currentRun = jobRunner.currentRun();
            LocalDate runDate = currentRun.getStartedAt()
                    .atZoneSameInstant(ZoneId.of("Asia/Kolkata")).toLocalDate();
            LocalDate weekStart = runDate.minusDays(runDate.getDayOfWeek().getValue() - 1L);
            markerRepository.upsert(weekStart, OffsetDateTime.now(clock),
                    currentRun.getId());
            log.info("[WeeklyDigestJob] Done — batches={} processed={} sent={} skipped={}",
                    result.batches(), result.processed(), result.sent(), result.skipped());
        }, outcomeAssertions::assertOutcome);
    }
}
