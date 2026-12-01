package com.example.kanban.application.service;

import com.example.kanban.application.command.CreateTaskCommand;
import com.example.kanban.domain.model.Priority;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CreateTaskCommandTest {

    @Test
    void should_default_to_medium_when_priority_is_omitted() {
        CreateTaskCommand command = new CreateTaskCommand(UUID.randomUUID(), "Title", null, null);

        assertThat(command.priority()).isEqualTo(Priority.DEFAULT).isEqualTo(Priority.MEDIUM);
    }

    @Test
    void should_keep_an_explicit_priority() {
        CreateTaskCommand command = new CreateTaskCommand(UUID.randomUUID(), "Title", null, Priority.URGENT);

        assertThat(command.priority()).isEqualTo(Priority.URGENT);
    }
}
