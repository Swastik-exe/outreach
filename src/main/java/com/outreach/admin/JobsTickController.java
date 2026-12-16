package com.outreach.admin;

import com.outreach.common.ApiErrorCode;
import com.outreach.common.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

@RestController
@RequiredArgsConstructor
public class JobsTickController {

    private static final long MIN_INTERVAL_MS = 5 * 60 * 1000L;

    private final AutomationCatchUpService catchUpService;
    private final Clock clock;
    private final AtomicLong lastTickMillis = new AtomicLong(0);

    @Value("${JOBS_TICK_SECRET:}")
    private String configuredSecret;

    @PostMapping("/internal/jobs/tick")
    public ResponseEntity<ApiResponse<Map<String, Object>>> tick(
            jakarta.servlet.http.HttpServletRequest request) {
        if (configuredSecret == null || configuredSecret.isBlank()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }

        String supplied = request.getHeader("X-Tick-Secret");
        boolean matches = supplied != null
                && MessageDigest.isEqual(
                        supplied.getBytes(StandardCharsets.UTF_8),
                        configuredSecret.getBytes(StandardCharsets.UTF_8));
        if (!matches) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(
                    ApiResponse.error("Invalid tick secret", ApiErrorCode.UNAUTHORIZED));
        }

        long now = clock.millis();
        long previous = lastTickMillis.get();
        if (previous > 0 && now - previous < MIN_INTERVAL_MS) {
            return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(
                    ApiResponse.error("Tick rate limited", ApiErrorCode.RATE_LIMITED));
        }

        if (!lastTickMillis.compareAndSet(previous, now)) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(
                    ApiResponse.error("Tick already in progress", ApiErrorCode.CONFLICT));
        }

        catchUpService.runStaleJobs();
        return ResponseEntity.ok(ApiResponse.ok(Map.of(
                "catchUp", "dispatched",
                "timestamp", now)));
    }
}
