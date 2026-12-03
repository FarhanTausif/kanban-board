package com.example.kanban.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PriorityTest {

    @Test
    void hasTheFourPriorities() {
        assertThat(Priority.values())
                .containsExactly(Priority.LOW, Priority.MEDIUM, Priority.HIGH, Priority.URGENT);
    }
}
