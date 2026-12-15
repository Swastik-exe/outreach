package com.outreach.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertTrue;

class TurnstileVerifierTest {

    @Test
    void skipsVerificationWhenSecretIsUnset() {
        TurnstileVerifier verifier = new TurnstileVerifier("", new ObjectMapper());
        assertTrue(verifier.verify(null));
        assertTrue(verifier.verify("anything"));
    }
}
