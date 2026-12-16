package com.outreach.notification;

import com.outreach.admin.ScheduledJobRunner;
import com.outreach.admin.JobOutcomeAssertions;
import com.outreach.tracker.Application;
import com.outreach.tracker.ApplicationRepository;
import com.outreach.admin.AutomationSettingsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.time.Duration;
import java.time.ZoneId;
import java.util.List;

/**
 * Daily 09:00 IST job: find all 'applied' apps with next_action_due in the past
 * and create a follow-up reminder notification for each.
 *
 * Redis key `followup:reminded:{appId}` (TTL 7 days) deduplicates so each app
 * gets at most one reminder per week even if it stays in 'applied' status.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FollowUpJob {

    private static final String REDIS_PREFIX = "followup:reminded:";

    private final ApplicationRepository appRepo;
    private final NotificationService   notifService;
    private final StringRedisTemplate   redis;
    private final ScheduledJobRunner    jobRunner;
    private final AutomationSettingsService automationSettingsService;
    private final JobOutcomeAssertions outcomeAssertions;

    @Value("${app.automation.follow-up-reminder-ttl:P7D}")
    private Duration reminderTtl;

    @Scheduled(cron = "0 0 9 * * *", zone = "Asia/Kolkata")
    @SchedulerLock(name = "follow_up_reminder",
                   lockAtLeastFor = "PT5M",
                   lockAtMostFor  = "PT55M")
    public void run() {
        jobRunner.runWithAssertion("follow_up_reminder", this::doRun,
                outcomeAssertions::assertOutcome);
    }

    private void doRun() {
        if (!automationSettingsService.isOutboundEnabled()) {
            log.info("FollowUpJob: outbound automation disabled");
            return;
        }
        log.info("FollowUpJob: scanning for overdue follow-ups (IST 09:00)");

        OffsetDateTime now = jobRunner.currentRun().getStartedAt()
                .atZoneSameInstant(ZoneId.of("Asia/Kolkata")).toOffsetDateTime();
        List<Application> due = appRepo.findAllFollowUpsDue(now);

        log.info("FollowUpJob: {} apps overdue for follow-up", due.size());

        int notified = 0;
        int skipped  = 0;

        for (Application app : due) {
            String redisKey = REDIS_PREFIX + app.getId();

            // Skip if reminded recently (dedup via Redis TTL)
            if (Boolean.TRUE.equals(redis.hasKey(redisKey))) {
                skipped++;
                continue;
            }

            try {
                notifService.create(
                        app.getUser(),
                        "follow_up_reminder",
                        "Follow-up due: " + app.getCompany(),
                        buildDraft(app),
                        buildGmailComposeUrl(app)
                );

                // Mark as reminded — TTL 7 days
                redis.opsForValue().set(redisKey, "1", reminderTtl);
                notified++;

            } catch (Exception e) {
                log.error("FollowUpJob: failed to notify for app {}: {}", app.getId(), e.getMessage());
            }
        }

        log.info("FollowUpJob: notified={} skipped={}", notified, skipped);
    }

    private String buildDraft(Application app) {
        String draft = "Hi"
                + (app.getRecruiterName() != null && !app.getRecruiterName().isBlank()
                ? " " + app.getRecruiterName() : "")
                + ",\n\nI wanted to follow up on my application for "
                + app.getRole() + " at " + app.getCompany()
                + ". I remain interested and would appreciate any update on the hiring process.\n\n"
                + "Thank you,\n"
                + app.getUser().getEmail();
        return draft.length() <= 1500 ? draft : draft.substring(0, 1500);
    }

    private String buildGmailComposeUrl(Application app) {
        String subject = "Follow-up: " + app.getRole() + " at " + app.getCompany();
        String recipient = app.getRecruiterEmail() != null
                ? app.getRecruiterEmail().trim() : "";
        String draft = buildDraft(app);
        return "https://mail.google.com/mail/?view=cm"
                + "&to=" + java.net.URLEncoder.encode(recipient, java.nio.charset.StandardCharsets.UTF_8)
                + "&su=" + java.net.URLEncoder.encode(subject, java.nio.charset.StandardCharsets.UTF_8)
                + "&body=" + java.net.URLEncoder.encode(draft, java.nio.charset.StandardCharsets.UTF_8);
    }
}
