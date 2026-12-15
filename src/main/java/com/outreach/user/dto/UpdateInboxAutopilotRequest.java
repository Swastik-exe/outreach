package com.outreach.user.dto;

import jakarta.validation.constraints.NotNull;

public record UpdateInboxAutopilotRequest(@NotNull Boolean enabled) {}
