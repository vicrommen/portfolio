package com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data access to {@link OutboxEventEntity}. A detail of the PostgreSQL outbox publisher.
 */
interface OutboxEventJpaRepository extends JpaRepository<OutboxEventEntity, UUID> {
}
