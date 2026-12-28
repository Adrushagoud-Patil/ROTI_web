package com.roti.ledger.common;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

/**
 * Optional owner password (HTTP Basic). Turned on only when APP_PASSWORD is set, e.g. on Render.
 * The browser shows its own login box once and then sends the password with every request.
 * /health stays open so Render's health check works.
 */
@Component
public class PasswordFilter extends OncePerRequestFilter {

    private final byte[] expected;

    public PasswordFilter(@Value("${APP_USERNAME:owner}") String username,
                          @Value("${APP_PASSWORD:}") String password) {
        this.expected = password.isBlank() ? null
                : (username + ":" + password).getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return expected == null || "/health".equals(request.getRequestURI());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (matches(request.getHeader("Authorization"))) {
            chain.doFilter(request, response);
            return;
        }
        response.setHeader("WWW-Authenticate", "Basic realm=\"Roti Ledger\", charset=\"UTF-8\"");
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.getWriter().write("{\"error\":{\"code\":\"UNAUTHORIZED\",\"message\":\"Password required\",\"details\":{}}}");
    }

    private boolean matches(String header) {
        if (header == null || !header.startsWith("Basic ")) {
            return false;
        }
        byte[] given;
        try {
            given = Base64.getDecoder().decode(header.substring(6).trim());
        } catch (IllegalArgumentException e) {
            return false;
        }
        // Constant-time compare, so response time does not leak how much of the password was right.
        return MessageDigest.isEqual(expected, given);
    }
}
