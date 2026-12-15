package com.outreach.user.dto;

import java.time.OffsetDateTime;

public record AiConsentResponse(
        boolean consented,
        OffsetDateTime consentedAt
) {}
