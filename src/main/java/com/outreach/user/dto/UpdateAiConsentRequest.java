package com.outreach.user.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateAiConsentRequest(
        @NotNull Boolean consent
) {}
