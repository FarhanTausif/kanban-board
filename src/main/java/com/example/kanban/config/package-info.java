/**
 * Spring configuration and bean wiring that is not a stereotype, such as the {@link java.time.Clock} bean,
 * the Spring Security filter chain and adapters, session revocation, account bootstrap, and the
 * {@code CurrentUserProvider} bean.
 *
 * <p>This is the composition root: it may depend on every layer, and no layer depends on it.
 */
package com.example.kanban.config;
