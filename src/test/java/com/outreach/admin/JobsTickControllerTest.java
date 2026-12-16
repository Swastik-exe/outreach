package com.outreach.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

class JobsTickControllerTest {

    @Test
    void badSecretReturnsUnauthorizedAndDoesNotCatchUp() {
        AutomationCatchUpService catchUp = mock(AutomationCatchUpService.class);
        JobsTickController controller = new JobsTickController(
                catchUp,
                Clock.fixed(Instant.parse("2026-12-16T10:00:00Z"), ZoneOffset.UTC));
        ReflectionTestUtils.setField(controller, "configuredSecret", "test-secret");
        HttpServletRequest request = mock(HttpServletRequest.class);
        org.mockito.Mockito.when(request.getHeader("X-Tick-Secret")).thenReturn("wrong");

        var response = controller.tick(request);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        verifyNoInteractions(catchUp);
    }

    @Test
    void validSecretRunsCatchUpAndRateLimitsSecondTick() {
        AutomationCatchUpService catchUp = mock(AutomationCatchUpService.class);
        Clock clock = Clock.fixed(Instant.parse("2026-12-16T10:00:00Z"), ZoneOffset.UTC);
        JobsTickController controller = new JobsTickController(catchUp, clock);
        ReflectionTestUtils.setField(controller, "configuredSecret", "test-secret");
        HttpServletRequest request = mock(HttpServletRequest.class);
        org.mockito.Mockito.when(request.getHeader("X-Tick-Secret")).thenReturn("test-secret");

        var first = controller.tick(request);
        var second = controller.tick(request);

        assertEquals(HttpStatus.OK, first.getStatusCode());
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, second.getStatusCode());
        verify(catchUp).runStaleJobs();
    }

    @Test
    void unsetSecretReturnsNotFound() {
        AutomationCatchUpService catchUp = mock(AutomationCatchUpService.class);
        JobsTickController controller = new JobsTickController(
                catchUp,
                Clock.fixed(Instant.parse("2026-12-16T10:00:00Z"), ZoneOffset.UTC));
        ReflectionTestUtils.setField(controller, "configuredSecret", "");

        var response = controller.tick(mock(HttpServletRequest.class));

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        verifyNoInteractions(catchUp);
    }
}
