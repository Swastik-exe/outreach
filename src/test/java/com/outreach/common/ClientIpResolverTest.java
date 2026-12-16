package com.outreach.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;

class ClientIpResolverTest {

    @Test
    void trustedHopIgnoresSpoofedLeadingAddress() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("X-Forwarded-For"))
                .thenReturn("203.0.113.10, 198.51.100.20");
        when(request.getRemoteAddr()).thenReturn("10.0.0.5");

        assertEquals("198.51.100.20", new ClientIpResolver(1).resolve(request));
    }

    @Test
    void zeroHopsUsesRemoteAddress() {
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getHeader("X-Forwarded-For"))
                .thenReturn("203.0.113.10");
        when(request.getRemoteAddr()).thenReturn("10.0.0.5");

        assertEquals("10.0.0.5", new ClientIpResolver(0).resolve(request));
    }
}
