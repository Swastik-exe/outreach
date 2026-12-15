package com.outreach.admin;

import com.outreach.auth.EmailNotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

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

    @Value("${app.alert.admin-email:}")
    private String adminEmail;

    @Value("${app.alert.webhook-url:}")
    private String alertWebhookUrl;

    @Value("${app.alert.heartbeat-base-url:}")
    private String heartbeatBaseUrl;

    private final ConcurrentHashMap<String, java.time.Instant> alertTimes =
            new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Runnable> registeredTasks =
            new ConcurrentHashMap<>();
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    public void run(String jobName, Runnable task) {
        run(jobName, task, null, 1);
    }

    public void run(String jobName, Runnable task, Integer itemsProcessed) {
        run(jobName, task, itemsProcessed, 1);
    }

    public void runWithAssertion(String jobName, Runnable task,
                                 Supplier<String> assertion) {
        run(jobName, () -> {
            task.run();
            String assertionError = assertion.get();
            if (assertionError != null && !assertionError.isBlank()) {
                throw new IllegalStateException(assertionError);
            }
        }, null);
    }

    public void run(String jobName, Runnable task, Integer itemsProcessed, int attempt) {
        registeredTasks.put(jobName, task);
        JobRun run = jobRunService.start(jobName, attempt);
        try {
            task.run();
            jobRunService.finish(run.getId(), "SUCCESS", itemsProcessed, null);
            failedJobTracker.recordSuccess(jobName);
            pingHeartbeat(jobName);
        } catch (Exception e) {
            String summary = sanitizeError(e.getMessage());
            log.error("[ScheduledJob] {} failed: {}", jobName, summary, e);
            if (attempt < MAX_ATTEMPTS) {
                jobRunService.scheduleRetry(run.getId(), attempt, summary);
            } else {
                jobRunService.deadLetter(run.getId());
            }
            failedJobTracker.recordFailure(jobName);
            alert(jobName, summary);
        }
    }

    public boolean rerun(String jobName, int attempt) {
        Runnable task = registeredTasks.get(jobName);
        if (task == null) return false;
        run(jobName, task, null, attempt);
        return true;
    }

    public boolean hasRegisteredTask(String jobName) {
        return registeredTasks.containsKey(jobName);
    }

    private void alert(String jobName, String summary) {
        java.time.Instant now = java.time.Instant.now();
        java.time.Instant previous = alertTimes.get(jobName);
        if (previous != null && previous.plusSeconds(3600).isAfter(now)) {
            return;
        }
        alertTimes.put(jobName, now);
        log.error("[Automation Alert] job={} error={}", jobName, summary);
        if (adminEmail != null && !adminEmail.isBlank()) {
            emailNotificationService.sendEmail(
                    adminEmail,
                    "Outreach automation alert: " + jobName,
                    "<p>Job: " + jobName + "</p><p>Error: " + summary + "</p>");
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
        if (heartbeatBaseUrl == null || heartbeatBaseUrl.isBlank()) return;
        String url = heartbeatBaseUrl + "/" + jobName;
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
}
