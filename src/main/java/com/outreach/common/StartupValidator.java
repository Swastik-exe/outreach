package com.outreach.common;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@Profile("!test")
public class StartupValidator implements ApplicationRunner {

    private static final List<String> REQUIRED_ALWAYS = List.of(
            "DATABASE_URL",
            "DATABASE_USERNAME",
            "DATABASE_PASSWORD",
            "REDIS_HOST",
            "REDIS_PORT",
            "JWT_SECRET",
            "FRONTEND_URL"
    );

    private static final List<String> REQUIRED_PROD = List.of(
            "CORS_ALLOWED_ORIGINS",
            "INBOUND_WEBHOOK_SECRET",
            "RESEND_API_KEY",
            "R2_ACCOUNT_ID",
            "R2_ACCESS_KEY",
            "R2_SECRET_KEY",
            "R2_BUCKET",
            "REDIS_PASSWORD",
            "RAZORPAY_KEY_ID",
            "RAZORPAY_KEY_SECRET",
            "RAZORPAY_WEBHOOK_SECRET"
    );

    private static final Map<String, Boolean> AUTOMATION_DURATIONS = Map.ofEntries(
            Map.entry("AUTOMATION_MISSED_RUN_GRACE", false),
            Map.entry("AUTOMATION_INBOUND_DRAFT_TTL", false),
            Map.entry("AUTOMATION_JOB_RUN_RETENTION", false),
            Map.entry("AUTOMATION_STUCK_RESUME_ANALYSIS_AGE", false),
            Map.entry("AUTOMATION_GITHUB_STALE_REFRESH_AGE", false),
            Map.entry("AUTOMATION_FOLLOW_UP_REMINDER_TTL", false),
            Map.entry("AUTOMATION_RETRY_FIRST_DELAY", false),
            Map.entry("AUTOMATION_RETRY_SECOND_DELAY", false),
            Map.entry("AUTOMATION_RETRY_THIRD_DELAY", false),
            Map.entry("AUTH_TOKEN_PURGE_GRACE", true)
    );

    @Override
    public void run(ApplicationArguments args) {
        Set<String> missing = new LinkedHashSet<>();

        for (String key : REQUIRED_ALWAYS) {
            if (isBlank(System.getenv(key))) {
                missing.add(key);
            }
        }

        missing.addAll(durationValidationMessages(
                AUTOMATION_DURATIONS,
                System::getenv));

        if (isProd()) {
            if (isBlank(System.getenv("JOBS_TICK_SECRET"))) {
                log.warn("Production warning: JOBS_TICK_SECRET is unset; jobs tick endpoint is disabled.");
            }
            if (isBlank(System.getenv("TURNSTILE_SECRET_KEY"))) {
                log.warn("Production warning: TURNSTILE_SECRET_KEY is unset; bot verification is disabled.");
            }

            for (String key : REQUIRED_PROD) {
                if (isBlank(System.getenv(key))) {
                    missing.add(key);
                }
            }

            if (isBlank(System.getenv("GEMINI_API_KEY"))
                    && isBlank(System.getenv("GROQ_API_KEY"))) {
                missing.add("GEMINI_API_KEY or GROQ_API_KEY (at least one required in prod)");
            }

            String cookieSecure = System.getenv("COOKIE_SECURE");
            if (cookieSecure == null || !cookieSecure.equalsIgnoreCase("true")) {
                missing.add("COOKIE_SECURE=true (required in prod)");
            }
        }

        if (!missing.isEmpty()) {
            log.error("====================================================");
            log.error("STARTUP FAILED - missing or invalid environment variables:");
            missing.forEach(key -> log.error("  * {}", key));
            log.error("Copy .env.example to .env and populate all values.");
            log.error("See DEPLOY-CHECKLIST.md for where to get each key.");
            log.error("====================================================");
            throw new IllegalStateException(
                    "Missing required env vars: " + String.join(", ", missing));
        }

        log.info("StartupValidator: all required environment variables are present.");
    }

    static List<String> durationValidationMessages(
            Map<String, Boolean> durations,
            Function<String, String> environment) {
        Set<String> messages = new LinkedHashSet<>();
        for (var entry : durations.entrySet()) {
            String value = environment.apply(entry.getKey());
            if (isBlank(value)) {
                continue;
            }
            try {
                Duration duration = Duration.parse(value);
                if (duration.isNegative()
                        || (!entry.getValue() && duration.isZero())) {
                    messages.add(entry.getKey() + " must be "
                            + (entry.getValue() ? "non-negative" : "positive"));
                }
            } catch (RuntimeException ignored) {
                messages.add(entry.getKey() + " must be an ISO-8601 duration");
            }
        }
        return new ArrayList<>(messages);
    }

    private static boolean isProd() {
        String profile = System.getenv("SPRING_PROFILES_ACTIVE");
        return profile != null && profile.contains("prod");
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
