package com.outreach.admin.dto;

import jakarta.validation.constraints.NotNull;

public record AutomationOutboundRequest(@NotNull Boolean enabled) {}
