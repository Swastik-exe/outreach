package com.outreach.tracker.dto;

import jakarta.validation.constraints.NotBlank;

public record StatusUpdateRequest(
        @NotBlank String status,
        @org.springframework.lang.Nullable String notes
) {}
