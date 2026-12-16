package com.outreach.resume;

import com.outreach.admin.ScheduledJobRunner;
import com.outreach.admin.JobOutcomeAssertions;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;

@Slf4j
@Component
@RequiredArgsConstructor
public class StuckAnalysisJob {

    private final ResumeRepository resumeRepository;
    private final ResumeAnalysisService analysisService;
    private final ScheduledJobRunner jobRunner;
    private final JobOutcomeAssertions outcomeAssertions;

    @Value("${app.automation.stuck-resume-analysis-age:PT15M}")
    private Duration stuckAnalysisAge;

    @Scheduled(cron = "0 */15 * * * *", zone = "Asia/Kolkata")
    @SchedulerLock(name = "stuck_resume_analysis_retry",
            lockAtLeastFor = "PT5M", lockAtMostFor = "PT10M")
    public void retryStuck() {
        jobRunner.runWithAssertion("stuck_resume_analysis_retry", () -> {
            OffsetDateTime cutoff = jobRunner.currentRun().getStartedAt()
                    .minus(stuckAnalysisAge);
            int retried = 0;
            var candidates = resumeRepository.findStuckAnalysisCandidates(
                    cutoff, 3, PageRequest.of(0, 50));
            for (Resume resume : candidates) {
                int attempts = resume.getAnalysisAttempts() == null
                        ? 0
                        : resume.getAnalysisAttempts();
                attempts++;
                try {
                    analysisService.analyze(resume, resume.getUser().getId());
                    resume.setAnalysisAttempts(attempts);
                    resume.setUpdatedAt(jobRunner.currentRun().getStartedAt());
                    resumeRepository.save(resume);
                    retried++;
                } catch (Exception e) {
                    resume.setAnalysisAttempts(attempts);
                    resume.setUpdatedAt(jobRunner.currentRun().getStartedAt());
                    if (attempts >= 3) {
                        resume.setAnalysisStatus("failed_final");
                    }
                    resumeRepository.save(resume);
                    log.warn("Stuck resume analysis retry failed for resume {}",
                            resume.getId(), e);
                }
            }
            log.info("Stuck analysis retry processed {}", retried);
        }, outcomeAssertions::assertOutcome);
    }
}
