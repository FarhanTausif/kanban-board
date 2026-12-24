package com.example.kanban.config;

import org.junit.jupiter.api.Test;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.json.ProblemDetailJacksonMixin;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;

class SecurityProblemResponseTest {

    private final JsonMapper jsonMapper = JsonMapper.builder()
            .addMixIn(ProblemDetail.class, ProblemDetailJacksonMixin.class)
            .build();

    @Test
    void writesAProblemDetailBodyWithTheConfiguredMapper() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/projects");
        MockHttpServletResponse response = new MockHttpServletResponse();

        SecurityProblemResponse.write(request, response, jsonMapper, 401, "unauthorized", "Unauthorized",
                "Authentication is required.");

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentType()).startsWith("application/problem+json");
        assertThat(response.getHeader("Cache-Control")).isEqualTo("no-store");
        JsonNode body = jsonMapper.readTree(response.getContentAsString());
        assertThat(body.get("type").asString()).isEqualTo("https://kanban.example/errors/unauthorized");
        assertThat(body.get("title").asString()).isEqualTo("Unauthorized");
        assertThat(body.get("status").intValue()).isEqualTo(401);
        assertThat(body.get("detail").asString()).isEqualTo("Authentication is required.");
        assertThat(body.get("instance").asString()).isEqualTo("/api/v1/projects");
        assertThat(body.has("properties")).isFalse();
    }

    @Test
    void encodesRequestUrisThatAreNotValidUriReferences() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/projects/\"quoted\"");
        MockHttpServletResponse response = new MockHttpServletResponse();

        SecurityProblemResponse.write(request, response, jsonMapper, 403, "forbidden", "Forbidden",
                "Access is denied.");

        assertThat(response.getStatus()).isEqualTo(403);
        JsonNode body = jsonMapper.readTree(response.getContentAsString());
        assertThat(body.get("instance").asString()).isEqualTo("/api/v1/projects/%22quoted%22");
    }
}
