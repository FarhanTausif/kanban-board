package com.example.kanban.config;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/**
 * Writes the small, fixed set of security {@code ProblemDetail} JSON bodies without pulling a JSON mapper
 * into the security filter chain. Values are escaped defensively.
 */
final class SecurityProblemResponse {

    private SecurityProblemResponse() {
    }

    static void write(HttpServletRequest request, HttpServletResponse response, int status, String type,
                      String title, String detail) throws IOException {
        String instance = request.getRequestURI();
        String body = """
                {"type":"https://kanban.example/errors/%s","title":"%s","status":%d,"detail":"%s","instance":"%s"}"""
                .formatted(json(type), json(title), status, json(detail), json(instance));
        response.setStatus(status);
        response.setContentType("application/problem+json");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");
        response.getWriter().write(body);
    }

    private static String json(String value) {
        StringBuilder escaped = new StringBuilder(value.length());
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            switch (character) {
                case '"' -> escaped.append("\\\"");
                case '\\' -> escaped.append("\\\\");
                case '\b' -> escaped.append("\\b");
                case '\f' -> escaped.append("\\f");
                case '\n' -> escaped.append("\\n");
                case '\r' -> escaped.append("\\r");
                case '\t' -> escaped.append("\\t");
                default -> {
                    if (character < 0x20) {
                        escaped.append("\\u%04x".formatted((int) character));
                    } else {
                        escaped.append(character);
                    }
                }
            }
        }
        return escaped.toString();
    }
}
