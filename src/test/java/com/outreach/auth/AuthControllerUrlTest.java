package com.outreach.auth;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import jakarta.servlet.http.HttpServletRequest;

import static com.outreach.auth.AuthController.normalizeFrontendUrl;
import static com.outreach.auth.AuthController.hasAntiCsrfHeader;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthControllerUrlTest {

    @Test
    void addsHttpsWhenSchemeMissing() {
        assertEquals("https://outreach-iota-ruddy.vercel.app",
                normalizeFrontendUrl("outreach-iota-ruddy.vercel.app"));
    }

    @Test
    void stripsTrailingSlash() {
        assertEquals("https://app.example.com",
                normalizeFrontendUrl("https://app.example.com/"));
    }

    @Test
    void rejectsMissingAntiCsrfHeader() {
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        Mockito.when(request.getHeader("X-Requested-With")).thenReturn(null);
        assertFalse(hasAntiCsrfHeader(request));
    }

    @Test
    void acceptsAntiCsrfHeader() {
        HttpServletRequest request = Mockito.mock(HttpServletRequest.class);
        Mockito.when(request.getHeader("X-Requested-With")).thenReturn("outreach");
        assertTrue(hasAntiCsrfHeader(request));
    }
}
