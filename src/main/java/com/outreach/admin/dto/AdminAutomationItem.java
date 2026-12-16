package com.outreach.admin.dto;

import java.time.OffsetDateTime;

public record AdminAutomationItem(
        String jobName,
        String schedule,
        OffsetDateTime lastRun,
        String lastStatus,
        double successRate7d,
        Integer itemsProcessed,
        OffsetDateTime nextExpectedRun,
        OffsetDateTime lastSuccess,
        Integer attempt,
        OffsetDateTime nextRetry,
        boolean deadLetter
) {}
