package com.example.kanban.domain.model;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class WorkflowStateTest {

    @Test
    void should_expose_the_board_column_order_and_the_persisted_names() {
        List<String> names = Arrays.stream(WorkflowState.values()).map(Enum::name).toList();

        assertThat(names).containsExactly("BACKLOG", "IN_PROGRESS", "REVIEW", "DONE");
    }
}
