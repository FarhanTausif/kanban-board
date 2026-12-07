package com.example.kanban.support;

import java.lang.reflect.Field;
import java.time.Instant;
import java.util.UUID;

/**
 * Assigns values that Hibernate owns in production (generated ids and entity timestamps) so unit-test
 * fixtures can stay deterministic. Persistence tests never use this; they let Hibernate assign the values.
 */
public final class TestEntities {

    private TestEntities() {
    }

    public static <T> T withId(T entity, UUID id) {
        return withField(entity, "id", id);
    }

    public static <T> T withTimestamps(T entity, Instant createdAt, Instant updatedAt) {
        withField(entity, "createdAt", createdAt);
        return withField(entity, "updatedAt", updatedAt);
    }

    public static <T> T withAudit(T entity, UUID id, Instant createdAt, Instant updatedAt) {
        withId(entity, id);
        return withTimestamps(entity, createdAt, updatedAt);
    }

    private static <T> T withField(T entity, String name, Object value) {
        try {
            Field field = entity.getClass().getDeclaredField(name);
            field.setAccessible(true);
            field.set(entity, value);
            return entity;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException("Cannot set field " + name + " on " + entity.getClass().getName(),
                    exception);
        }
    }
}
