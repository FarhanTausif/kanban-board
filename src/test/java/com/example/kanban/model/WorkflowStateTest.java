package com.example.kanban.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class WorkflowStateTest {

    @Test
    void hasTheFourBoardColumnsInOrder() {
        assertThat(WorkflowState.values())
                .containsExactly(WorkflowState.BACKLOG, WorkflowState.IN_PROGRESS, WorkflowState.REVIEW,
                        WorkflowState.DONE);
    }
}
