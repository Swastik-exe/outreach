package com.outreach.profile;

import com.outreach.admin.ScheduledJobRunner;
import com.outreach.admin.JobOutcomeAssertions;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;

@Slf4j
@Component
@RequiredArgsConstructor
public class GitHubRefreshJob {

    private final UserProfileRepository profileRepository;
    private final ProfileService profileService;
    private final ScheduledJobRunner jobRunner;
    private final JobOutcomeAssertions outcomeAssertions;

    @Value("${app.automation.github-stale-refresh-age:P7D}")
    private Duration staleRefreshAge;

    @Scheduled(cron = "0 0 4 * * 0", zone = "Asia/Kolkata")
    @SchedulerLock(name = "github_stale_refresh",
            lockAtLeastFor = "PT10M", lockAtMostFor = "PT2H")
    public void refreshStaleProfiles() {
        AtomicInteger selectedCount = new AtomicInteger();
        AtomicInteger processed = new AtomicInteger();
        AtomicInteger failures = new AtomicInteger();
        jobRunner.runWithAssertion("github_stale_refresh", () -> {
            OffsetDateTime startedAt = jobRunner.currentRun().getStartedAt();
            OffsetDateTime cutoff = startedAt.minus(staleRefreshAge);
            List<UserProfile> selected = profileRepository.findStaleGithubProfiles(
                    cutoff, PageRequest.of(0, 50));
            selectedCount.set(selected.size());
            for (UserProfile profile : selected) {
                try {
                    profileService.syncGitHub(profile.getUser().getId());
                    processed.incrementAndGet();
                } catch (Exception e) {
                    failures.incrementAndGet();
                    log.warn("GitHub refresh failed for user {}",
                            profile.getUser().getId(), e);
                }
            }
            jobRunner.currentRun().setItemsProcessed(processed.get());
            log.info("GitHub stale refresh selected={} processed={} failures={}",
                    selectedCount.get(), processed.get(), failures.get());
        }, run -> outcomeAssertions.assertGithubRefresh(
                selectedCount.get(), processed.get(), failures.get()));
    }
}
