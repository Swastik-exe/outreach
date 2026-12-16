package com.outreach.user;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;

class UserBuilderTest {

    @Test
    void inboxAutopilotIsDisabledByDefaultWhenUsingBuilder() {
        assertFalse(User.builder().build().getInboxAutopilotEnabled());
    }
}
