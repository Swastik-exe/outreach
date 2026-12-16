package com.outreach.tracker.dto;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record ApplicationResponse(
        UUID id,
        String company,
        String companyCanonical,
        String role,
        String roleCanonical,
        @org.springframework.lang.Nullable
        String source,
        @org.springframework.lang.Nullable
        String sourcePlatform,
        @org.springframework.lang.Nullable
        String jobUrl,
        LocalDate appliedDate,
        @org.springframework.lang.Nullable
        UUID resumeId,
        @org.springframework.lang.Nullable
        String currentStatus,
        @org.springframework.lang.Nullable
        String priority,
        @org.springframework.lang.Nullable
        String recruiterName,
        @org.springframework.lang.Nullable
        String recruiterEmail,
        @org.springframework.lang.Nullable
        String nextAction,
        @org.springframework.lang.Nullable
        OffsetDateTime nextActionDue,
        @org.springframework.lang.Nullable
        Integer responseLatencyDays,
        @org.springframework.lang.Nullable
        String notes,
        @org.springframework.lang.Nullable
        OffsetDateTime createdAt,
        @org.springframework.lang.Nullable
        OffsetDateTime updatedAt,
        /** Populated only on GET /applications/{id} and GET /applications/{id}/timeline. */
        @org.springframework.lang.Nullable List<TimelineEntryResponse> timeline
) {}
