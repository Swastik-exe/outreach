package com.outreach.common;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;

class StartupValidatorTest {

    @Test
    void duplicateInvalidDurationsProduceOneMessageEach() {
        Map<String, Boolean> durations = Map.of(
                "BAD_ONE", false,
                "BAD_TWO", false
        );

        var messages = StartupValidator.durationValidationMessages(
                durations,
                key -> "not-a-duration");

        assertEquals(2, messages.size());
        assertEquals(2, messages.stream().distinct().count());
    }
}
