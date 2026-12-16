package com.outreach.admin;

import com.outreach.auth.EmailNotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.env.Environment;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.UUID;

/**
 * Wraps {@code @Scheduled} job bodies — logs + increments {@link FailedJobTracker} on throw
 * without rethrowing (scheduler thread must keep running).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ScheduledJobRunner {

    private static final int MAX_ATTEMPTS = 4;

    private final FailedJobTracker failedJobTracker;
    private final JobRunService jobRunService;
    private final EmailNotificationService emailNotificationService;
    private final Environment environment;

    @Value("${app.alert.admin-email:}")
    private String adminEmail;

    @Value("${app.alert.webhook-url:}")
    private String alertWebhookUrl;

    private final ThreadLocal<RunContext> invocation = new ThreadLocal<>();
    private final ThreadLocal<JobRun> activeRun = new ThreadLocal<>();
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    public void run(String jobName, Runnable task) {
        run(jobName, task, () -> null, null);
    }

    public void run(String jobName, Runnable task, Integer itemsProcessed) {
        run(jobName, task, () -> itemsProcessed, null);
    }

    public void runWithAssertion(String jobName, Runnable task,
                                 Function<JobRun, String> assertion) {
        run(jobName, task, () -> null, assertion);
    }

    public void runWithAssertion(String jobName, Runnable task,
                                 Supplier<Integer> itemsProcessed,
                                 Function<JobRun, String> assertion) {
        run(jobName, task, itemsProcessed, assertion);
    }

    private void run(String jobName, Runnable task, Supplier<Integer> itemsProcessed,
                     Function<JobRun, String> assertion) {
        RunContext context = invocation.get();
        int attempt = context != null && context.jobName.equals(jobName)
                ? context.attempt : 1;
        if (context != null && context.jobName.equals(jobName)) {
            context.runEntered = true;
        }
        JobRun run = jobRunService.start(jobName, attempt);
        activeRun.set(run);
        try {
            task.run();
            Integer processed = itemsProcessed.get();
            if (processed != null) {
                run.setItemsProcessed(processed);
            }
            if (assertion != null) {
                String assertionError = assertion.apply(run);
                if (assertionError != null && !assertionError.isBlank()) {
                    throw new IllegalStateException(assertionError);
                }
            }
            jobRunService.finish(run.getId(), "SUCCESS", run.getItemsProcessed(), null);
            failedJobTracker.recordSuccess(jobName);
            pingHeartbeat(jobName);
        } catch (Exception e) {
            String summary = sanitizeError(e.getMessage());
            log.error("[ScheduledJob] {} failed: {}", jobName, summary, e);
            if (attempt < MAX_ATTEMPTS) {
                jobRunService.scheduleRetry(run.getId(), attempt, summary);
            } else {
                jobRunService.deadLetter(run.getId(), summary);
                alertIfDue(jobName, summary);
            }
            failedJobTracker.recordFailure(jobName);
        } finally {
            activeRun.remove();
        }
    }

    public JobRun currentRun() {
        JobRun run = activeRun.get();
        if (run == null) {
            throw new IllegalStateException("No scheduled job is currently running");
        }
        return run;
    }

    public boolean runRegistered(String jobName, int attempt, Runnable task) {
        RunContext context = new RunContext(jobName, attempt);
        invocation.set(context);
        try {
            task.run();
        } finally {
            invocation.remove();
        }
        if (!context.runEntered) {
            jobRunService.recordSkippedLocked(jobName, attempt);
            return false;
        }
        return true;
    }

    public void deadLetter(UUID jobRunId, String jobName, String summary) {
        jobRunService.deadLetter(jobRunId, summary);
        alertIfDue(jobName, summary);
    }

    private void alertIfDue(String jobName, String summary) {
        if (jobRunService.claimAlert(jobName)) {
            alert(jobName, summary);
        }
    }

    private void alert(String jobName, String summary) {
        log.error("[Automation Alert] job={} error={}", jobName, summary);
        if (adminEmail != null && !adminEmail.isBlank()) {
            try {
                emailNotificationService.sendEmail(
                        adminEmail,
                        "Outreach automation alert: " + jobName,
                        "<p>Job: " + jobName + "</p><p>Error: " + summary + "</p>");
            } catch (Exception e) {
                log.warn("[Automation Alert] email failed for job={}", jobName, e);
            }
        }
        if (alertWebhookUrl != null && !alertWebhookUrl.isBlank()) {
            try {
                String body = "{\"content\":\"Outreach automation alert: "
                        + jobName.replace("\"", "'") + " - "
                        + summary.replace("\"", "'") + "\"}";
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(alertWebhookUrl))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(body))
                        .timeout(Duration.ofSeconds(10))
                        .build();
                http.send(request, HttpResponse.BodyHandlers.discarding());
            } catch (Exception e) {
                log.warn("[Automation Alert] webhook failed: {}", e.getMessage());
            }
        }
    }

    private void pingHeartbeat(String jobName) {
        String baseUrl = environment.getProperty("app.alert.heartbeat-base-url", "");
        if (baseUrl == null || baseUrl.isBlank()) return;
        String url = baseUrl + "/" + jobName;
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .GET()
                    .timeout(Duration.ofSeconds(10))
                    .build();
            http.send(request, HttpResponse.BodyHandlers.discarding());
        } catch (Exception e) {
            log.warn("[Heartbeat] {} ping failed: {}", jobName, e.getMessage());
        }
    }

    private String sanitizeError(String message) {
        if (message == null || message.isBlank()) return "Job failed";
        String clean = message.replaceAll("[\\r\\n]+", " ").trim();
        return clean.length() <= 500 ? clean : clean.substring(0, 500);
    }

    private static final class RunContext {
        private final String jobName;
        private final int attempt;
        private boolean runEntered;

        private RunContext(String jobName, int attempt) {
            this.jobName = jobName;
            this.attempt = attempt;
        }
    }
}
