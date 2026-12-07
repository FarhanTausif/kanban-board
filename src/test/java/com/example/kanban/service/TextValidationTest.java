package com.example.kanban.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TextValidationTest {

    @Test
    void rejectsNullText() {
        assertThatThrownBy(() -> TextValidation.requireNonBlank(null, "name"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("name must not be blank");
    }

    @Test
    void rejectsBlankText() {
        assertThatThrownBy(() -> TextValidation.requireNonBlank("   ", "name"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("name must not be blank");
    }

    @Test
    void returnsTrimmedText() {
        assertThat(TextValidation.requireNonBlank("  Board  ", "name")).isEqualTo("Board");
    }
}
