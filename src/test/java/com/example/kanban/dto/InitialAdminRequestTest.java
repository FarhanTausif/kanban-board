package com.example.kanban.dto;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class InitialAdminRequestTest {

    @Test
    void toStringRedactsThePassword() {
        InitialAdminRequest request = new InitialAdminRequest("root", "root@example.test",
                "correct-horse-battery-staple");

        assertThat(request.toString())
                .contains("username=root")
                .contains("email=root@example.test")
                .contains("password=<redacted>")
                .doesNotContain("correct-horse-battery-staple");
    }
}
