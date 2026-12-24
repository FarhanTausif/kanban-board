package com.example.kanban.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.web.util.UriUtils;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;

/**
 * Writes the small, fixed set of security {@code ProblemDetail} JSON bodies with the application's
 * configured mapper, keeping serialization consistent with the REST advice.
 */
final class SecurityProblemResponse {

    private static final String ERROR_TYPE_BASE = "https://kanban.example/errors/";

    private SecurityProblemResponse() {
    }

    static void write(HttpServletRequest request, HttpServletResponse response, JsonMapper jsonMapper,
                      int status, String type, String title, String detail) throws IOException {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(status), detail);
        problem.setType(URI.create(ERROR_TYPE_BASE + type));
        problem.setTitle(title);
        problem.setInstance(instanceUri(request.getRequestURI()));

        response.setStatus(status);
        response.setContentType("application/problem+json");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");
        response.getWriter().write(jsonMapper.writeValueAsString(problem));
    }

    private static URI instanceUri(String requestUri) {
        try {
            return URI.create(requestUri);
        } catch (IllegalArgumentException exception) {
            return URI.create(UriUtils.encodePath(requestUri, StandardCharsets.UTF_8));
        }
    }
}
