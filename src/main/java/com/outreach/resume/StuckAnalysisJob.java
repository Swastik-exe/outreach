package com.outreach.resume;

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
public class StuckAnalysisJob {

    private final ResumeRepository resumeRepository;
    private final ResumeAnalysisService analysisService;
    private final ScheduledJobRunner jobRunner;

    @Scheduled(cron = "0 */15 * * * *", zone = "Asia/Kolkata")
    @SchedulerLock(name = "stuck_resume_analysis_retry",
            lockAtLeastFor = "PT5M", lockAtMostFor = "PT10M")
    public void retryStuck() {
        jobRunner.run("stuck_resume_analysis_retry", () -> {
            OffsetDateTime cutoff = OffsetDateTime.now().minusMinutes(15);
            int retried = 0;
            for (Resume resume : resumeRepository.findAll()) {
                if (resume.getCreatedAt() == null
                        || resume.getCreatedAt().isAfter(cutoff)) continue;
                if (!"pending".equals(resume.getAnalysisStatus())
                        && !"processing".equals(resume.getAnalysisStatus())
                        && !"failed".equals(resume.getAnalysisStatus())) continue;
                try {
                    analysisService.analyze(resume, resume.getUser().getId());
                    retried++;
                } catch (Exception e) {
                    log.warn("Stuck resume {} retry failed: {}",
                            resume.getId(), e.getMessage());
                }
            }
            log.info("Stuck analysis retry processed {}", retried);
        });
    }
}
