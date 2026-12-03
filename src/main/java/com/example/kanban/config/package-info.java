/**
 * Spring configuration and bean wiring that is not a stereotype, such as the {@link java.time.Clock} bean,
 * the {@code CurrentUserProvider} bean, and the local-user bootstrap.
 *
 * <p>This is the composition root: it may depend on every layer, and no layer depends on it.
 */
package com.example.kanban.config;
