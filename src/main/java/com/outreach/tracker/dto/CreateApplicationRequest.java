package com.outreach.tracker.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.UUID;

public record CreateApplicationRequest(
        @org.springframework.lang.NonNull @NotBlank String company,
        @org.springframework.lang.NonNull @NotBlank String role,
        /** manual | forwarded_email — defaults to "manual" if null */
        @org.springframework.lang.Nullable String source,
        @org.springframework.lang.NonNull @NotNull LocalDate appliedDate,
        @org.springframework.lang.Nullable String jobUrl,
        @org.springframework.lang.Nullable UUID resumeId,
        @org.springframework.lang.Nullable String notes,
        /** low | medium | high — defaults to "medium" if null */
        @org.springframework.lang.Nullable String priority
) {}
