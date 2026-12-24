package com.example.kanban.service;

import com.example.kanban.exception.InvalidRequestException;
import com.example.kanban.model.Task;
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
    void rejectsTextLongerThanTheLimit() {
        assertThatThrownBy(() -> TextValidation.requireMaxLength(
                "a".repeat(Task.MAX_TITLE_LENGTH + 1), "title", Task.MAX_TITLE_LENGTH))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("title must be at most " + Task.MAX_TITLE_LENGTH + " characters")
                .extracting(exception -> ((InvalidRequestException) exception).getField())
                .isEqualTo("title");
    }

    @Test
    void acceptsTextAtTheLimitAfterTrimming() {
        String atLimit = "a".repeat(Task.MAX_TITLE_LENGTH);

        assertThat(TextValidation.requireMaxLength("  " + atLimit + "  ", "title", Task.MAX_TITLE_LENGTH))
                .isEqualTo(atLimit);
    }

    @Test
    void acceptsNullAndTextAtTheLimitForOptionalFields() {
        assertThat(TextValidation.requireOptionalMaxLength(null, "description", 10)).isNull();
        assertThat(TextValidation.requireOptionalMaxLength("0123456789", "description", 10))
                .isEqualTo("0123456789");
    }

    @Test
    void rejectsOptionalTextLongerThanTheLimit() {
        assertThatThrownBy(() -> TextValidation.requireOptionalMaxLength(
                "a".repeat(11), "description", 10))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessage("description must be at most 10 characters")
                .extracting(exception -> ((InvalidRequestException) exception).getField())
                .isEqualTo("description");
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
