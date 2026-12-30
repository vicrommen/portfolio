/**
 * PostgreSQL (JPA) adapter of the transactional outbox, shared by the microservices that publish
 * events: the entity of the {@code outbox_events} table and the auto-configuration that registers it.
 * Part of the {@code outbox-events} feature of the shared kernel, so only the microservices that require it
 * get JPA classes from the shared kernel.
 */
package com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql;
