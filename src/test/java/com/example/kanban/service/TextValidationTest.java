package com.example.kanban.service;

import com.example.kanban.exception.InvalidRequestException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TextValidationTest {

    @Test
    void rejectsNullText() {
        assertThatThrownBy(() -> TextValidation.requireNonBlank(null, "name"))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("name must not be blank")
                .extracting(exception -> ((InvalidRequestException) exception).getField())
                .isEqualTo("name");
    }

    @Test
    void rejectsBlankText() {
        assertThatThrownBy(() -> TextValidation.requireNonBlank("   ", "name"))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("name must not be blank");
    }

    @Test
    void returnsTrimmedText() {
        assertThat(TextValidation.requireNonBlank("  Board  ", "name")).isEqualTo("Board");
    }

    @Test
    void rejectsAnInvalidPrefixAsARequestValidationFailure() {
        assertThatThrownBy(() -> TextValidation.requireProjectPrefix("1"))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("projectPrefix")
                .extracting(exception -> ((InvalidRequestException) exception).getField())
                .isEqualTo("projectPrefix");
    }
}
