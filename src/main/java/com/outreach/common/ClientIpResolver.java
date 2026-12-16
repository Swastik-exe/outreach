package com.outreach.common;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Arrays;
import java.util.List;

@Component
public class ClientIpResolver {

    private final int trustedProxyHops;

    public ClientIpResolver(
            @Value("${TRUSTED_PROXY_HOPS:${trusted.proxy.hops:1}}") int trustedProxyHops) {
        this.trustedProxyHops = Math.max(0, trustedProxyHops);
    }

    public String resolve(HttpServletRequest request) {
        if (trustedProxyHops == 0) {
            return request.getRemoteAddr();
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded == null || forwarded.isBlank()) {
            return request.getRemoteAddr();
        }

        List<String> addresses = Arrays.stream(forwarded.split(","))
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .toList();
        if (addresses.isEmpty()) {
            return request.getRemoteAddr();
        }

        int index = Math.min(addresses.size() - 1,
                Math.max(0, addresses.size() - trustedProxyHops));
        return addresses.get(index);
    }
}
