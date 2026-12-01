package com.example.kanban.domain.model;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PriorityTest {

    @Test
    void should_expose_the_names_persisted_by_the_database_constraint() {
        List<String> names = Arrays.stream(Priority.values()).map(Enum::name).toList();

        assertThat(names).containsExactly("LOW", "MEDIUM", "HIGH", "URGENT");
    }

    @Test
    void should_default_to_medium_when_no_priority_is_supplied() {
        assertThat(Priority.DEFAULT).isEqualTo(Priority.MEDIUM);
    }
}
