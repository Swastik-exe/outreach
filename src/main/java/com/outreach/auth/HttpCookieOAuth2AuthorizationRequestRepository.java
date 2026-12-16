package com.outreach.auth;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.oauth2.client.web.AuthorizationRequestRepository;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.stereotype.Component;
import org.springframework.core.serializer.DefaultDeserializer;
import org.springframework.util.SerializationUtils;

import java.io.ByteArrayInputStream;
import java.util.Arrays;
import java.util.Base64;
import java.util.Optional;

/**
 * Stores the OAuth2 authorization request in a short-lived HttpOnly cookie
 * so the backend stays fully stateless (no HTTP session needed).
 */
@Slf4j
@Component
public class HttpCookieOAuth2AuthorizationRequestRepository
        implements AuthorizationRequestRepository<OAuth2AuthorizationRequest> {

    static final String COOKIE_NAME = "OAUTH2_AUTH_REQ";
    private static final int COOKIE_MAX_AGE = 180; // 3 minutes

    @Override
    @org.springframework.lang.Nullable
    public OAuth2AuthorizationRequest loadAuthorizationRequest(
            @org.springframework.lang.Nullable HttpServletRequest request) {
        request = java.util.Objects.requireNonNull(request, "request");
        return getCookie(request, COOKIE_NAME)
                .map(c -> deserialize(c.getValue()))
                .orElse(null);
    }

    @Override
    public void saveAuthorizationRequest(@org.springframework.lang.Nullable OAuth2AuthorizationRequest authReq,
                                         @org.springframework.lang.Nullable HttpServletRequest request,
                                         @org.springframework.lang.Nullable HttpServletResponse response) {
        request = java.util.Objects.requireNonNull(request, "request");
        response = java.util.Objects.requireNonNull(response, "response");
        if (authReq == null) {
            deleteCookie(request, response, COOKIE_NAME);
            return;
        }
        Cookie cookie = new Cookie(COOKIE_NAME, serialize(authReq));
        cookie.setPath("/");
        cookie.setHttpOnly(true);
        cookie.setMaxAge(COOKIE_MAX_AGE);
        response.addCookie(cookie);
    }

    @Override
    @org.springframework.lang.Nullable
    public OAuth2AuthorizationRequest removeAuthorizationRequest(
            @org.springframework.lang.Nullable HttpServletRequest request,
            @org.springframework.lang.Nullable HttpServletResponse response) {
        request = java.util.Objects.requireNonNull(request, "request");
        response = java.util.Objects.requireNonNull(response, "response");
        OAuth2AuthorizationRequest req = loadAuthorizationRequest(request);
        deleteCookie(request, response, COOKIE_NAME);
        return req;
    }

    private String serialize(Object obj) {
        return Base64.getUrlEncoder().encodeToString(SerializationUtils.serialize(obj));
    }

    @org.springframework.lang.Nullable
    private OAuth2AuthorizationRequest deserialize(String value) {
        try {
            byte[] serialized = Base64.getUrlDecoder().decode(value);
            Object obj = new DefaultDeserializer().deserialize(new ByteArrayInputStream(serialized));
            return (OAuth2AuthorizationRequest) obj;
        } catch (Exception e) {
            log.debug("OAuth2 cookie deserialization failed", e);
            return null;
        }
    }

    private Optional<Cookie> getCookie(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) return Optional.empty();
        return Arrays.stream(cookies).filter(c -> name.equals(c.getName())).findFirst();
    }

    private void deleteCookie(HttpServletRequest request, HttpServletResponse response, String name) {
        getCookie(request, name).ifPresent(c -> {
            Cookie del = new Cookie(name, "");
            del.setPath("/");
            del.setMaxAge(0);
            response.addCookie(del);
        });
    }
}
