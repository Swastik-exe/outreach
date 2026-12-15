package com.outreach.profile;

import com.outreach.admin.ScheduledJobRunner;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;

@Slf4j
@Component
@RequiredArgsConstructor
public class GitHubRefreshJob {

    private final UserProfileRepository profileRepository;
    private final ProfileService profileService;
    private final ScheduledJobRunner jobRunner;

    @Scheduled(cron = "0 0 4 * * 0", zone = "Asia/Kolkata")
    @SchedulerLock(name = "github_stale_refresh",
            lockAtLeastFor = "PT10M", lockAtMostFor = "PT2H")
    public void refreshStaleProfiles() {
        jobRunner.run("github_stale_refresh", () -> {
            OffsetDateTime cutoff = OffsetDateTime.now().minusDays(7);
            int refreshed = 0;
            for (UserProfile profile : profileRepository.findAll()) {
                if (!Boolean.TRUE.equals(profile.getGithubConnected())) continue;
                if (profile.getGithubLastFetched() != null
                        && profile.getGithubLastFetched().isAfter(cutoff)) continue;
                if (profile.getGithubUsername() == null
                        || profile.getGithubUsername().isBlank()) continue;
                try {
                    profileService.syncGitHub(profile.getUser().getId());
                    refreshed++;
                    if (refreshed >= 50) break;
                } catch (Exception e) {
                    log.warn("GitHub refresh failed for user {}: {}",
                            profile.getUser().getId(), e.getMessage());
                }
            }
            log.info("GitHub stale refresh processed {}", refreshed);
        });
    }
}
