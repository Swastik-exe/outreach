package com.outreach.admin;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JobRunServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-05T00:00:00Z");

    @Mock JobRunRepository jobRunRepository;
    @Mock AutomationJobAlertRepository alertRepository;
    private JobRunService service;

    @BeforeEach
    void setUp() {
        service = new JobRunService(jobRunRepository, alertRepository,
                Clock.fixed(NOW, ZoneOffset.UTC));
        ReflectionTestUtils.setField(service, "firstRetryDelay", Duration.ofMinutes(1));
        ReflectionTestUtils.setField(service, "secondRetryDelay", Duration.ofMinutes(5));
        ReflectionTestUtils.setField(service, "thirdRetryDelay", Duration.ofMinutes(15));
    }

    @Test
    void schedulesRetriesAtOneFiveAndFifteenMinutesFromInjectedClock() {
        Duration[] delays = {
                Duration.ofMinutes(1), Duration.ofMinutes(5), Duration.ofMinutes(15)
        };
        for (int attempt = 1; attempt <= delays.length; attempt++) {
            UUID id = UUID.randomUUID();
            JobRun run = JobRun.builder().id(id).attempt(attempt).build();
            when(jobRunRepository.findById(id)).thenReturn(Optional.of(run));

            service.scheduleRetry(id, attempt, "failed");

            assertEquals(OffsetDateTime.ofInstant(NOW.plus(delays[attempt - 1]),
                    ZoneOffset.UTC), run.getNextAttemptAt());
        }
    }

    @Test
    void alertClaimUsesOneHourWindowAndInjectedClock() {
        OffsetDateTime now = OffsetDateTime.ofInstant(NOW, ZoneOffset.UTC);
        when(alertRepository.claimAlert("job", now, now.minusHours(1))).thenReturn(0);

        assertFalse(service.claimAlert("job"));

        verify(alertRepository).claimAlert("job", now, now.minusHours(1));
    }
}
