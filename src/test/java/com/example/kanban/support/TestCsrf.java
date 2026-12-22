package com.example.kanban.support;

import jakarta.servlet.http.Cookie;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.UUID;

/**
 * Test CSRF request postprocessor that works with the configured cookie-based CSRF repository without
 * mutating the shared security filter chain. It supplies the same raw token as both the {@code XSRF-TOKEN}
 * cookie and the {@code X-XSRF-TOKEN} header, so form and API POSTs pass CSRF validation.
 */
public final class TestCsrf {

    private TestCsrf() {
    }

    public static RequestPostProcessor csrf() {
        return request -> {
            String token = UUID.randomUUID().toString();
            request.setCookies(new Cookie("XSRF-TOKEN", token));
            request.addHeader("X-XSRF-TOKEN", token);
            return request;
        };
    }
}
