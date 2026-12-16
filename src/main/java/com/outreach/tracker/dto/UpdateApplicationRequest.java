package com.outreach.tracker.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.UUID;

/** All fields optional — only non-null fields are patched. */
public record UpdateApplicationRequest(
        @org.springframework.lang.Nullable @Size(max = 200) String company,
        @org.springframework.lang.Nullable @Size(max = 200) String role,
        @org.springframework.lang.Nullable LocalDate appliedDate,
        @org.springframework.lang.Nullable @Size(max = 500) String jobUrl,
        @org.springframework.lang.Nullable UUID resumeId,
        @org.springframework.lang.Nullable @Size(max = 5000) String notes,
        @Pattern(regexp = "low|medium|high", message = "priority must be low, medium, or high")
        @org.springframework.lang.Nullable String priority,
        @org.springframework.lang.Nullable @Size(max = 200) String recruiterName,
        @org.springframework.lang.Nullable @Email @Size(max = 320) String recruiterEmail,
        @org.springframework.lang.Nullable @Size(max = 2000) String nextAction,
        @org.springframework.lang.Nullable OffsetDateTime nextActionDue
) {}
