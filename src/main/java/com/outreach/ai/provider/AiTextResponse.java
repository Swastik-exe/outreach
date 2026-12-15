package com.outreach.ai.provider;

public record AiTextResponse(
        String text,
        String provider,
        String model,
        int inputTokens,
        int outputTokens
) {}
