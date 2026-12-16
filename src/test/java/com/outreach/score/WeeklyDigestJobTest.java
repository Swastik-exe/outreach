package com.outreach.score;

import com.outreach.admin.AutomationSettingsService;
import com.outreach.admin.JobOutcomeAssertions;
import com.outreach.admin.ScheduledJobRunner;
import org.junit.jupiter.api.Test;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;

class WeeklyDigestJobTest {

    @Test
    void outboundKillSwitchPreventsDigestExecution() {
        WeeklyDigestService digestService = mock(WeeklyDigestService.class);
        ScheduledJobRunner jobRunner = mock(ScheduledJobRunner.class);
        AutomationSettingsService settings = mock(AutomationSettingsService.class);
        JobOutcomeAssertions assertions = mock(JobOutcomeAssertions.class);
        WeeklyDigestMarkerRepository markerRepository =
                mock(WeeklyDigestMarkerRepository.class);
        when(settings.isOutboundEnabled()).thenReturn(false);
        doAnswer(invocation -> {
            ((Runnable) invocation.getArgument(1)).run();
            return null;
        }).when(jobRunner).runWithAssertion(
                eq("weekly_digest"), any(Runnable.class), any(java.util.function.Function.class));

        new WeeklyDigestJob(digestService, jobRunner, settings, assertions,
                markerRepository, Clock.systemUTC()).run();

        verify(digestService, never()).runWeeklyDigest();
    }
}
