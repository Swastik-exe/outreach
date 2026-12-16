package com.outreach.auth;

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

/**
 * Hard-deletes expired/used auth artifacts after the configured grace period.
 * The default is zero hours to preserve the existing retention behavior.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ExpiredAuthPurgeJob {

    private final EmailVerificationTokenRepository emailVerificationTokenRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final UserSessionRepository userSessionRepository;
    private final ScheduledJobRunner jobRunner;
    private final JobOutcomeAssertions outcomeAssertions;

    @Value("${app.auth.purge-grace:PT0S}")
    private Duration purgeGrace;

    @Scheduled(cron = "0 45 3 * * *", zone = "Asia/Kolkata")
    @SchedulerLock(name = "expired_auth_purge",
                   lockAtLeastFor = "PT1M",
                   lockAtMostFor = "PT10M")
    @Transactional
    public void run() {
        jobRunner.runWithAssertion("expired_auth_purge", () -> {
            OffsetDateTime now = OffsetDateTime.now().minus(purgeGrace);
            int verification = emailVerificationTokenRepository.deleteExpiredOrUsedBefore(now, now);
            int resets = passwordResetTokenRepository.deleteExpiredOrUsedBefore(now, now);
            int sessions = userSessionRepository.deleteExpiredBefore(now);
            log.info(
                    "ExpiredAuthPurgeJob: deleted verificationTokens={} passwordResetTokens={} sessions={}",
                    verification, resets, sessions);
        }, outcomeAssertions::assertOutcome);
    }
}
