package com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data access to {@link OutboxReplyEntity}. A detail of the PostgreSQL publisher of the replies.
 */
interface OutboxReplyJpaRepository extends JpaRepository<OutboxReplyEntity, UUID> {
}
