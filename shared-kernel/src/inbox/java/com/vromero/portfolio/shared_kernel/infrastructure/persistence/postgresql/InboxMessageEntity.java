package com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql;

import java.time.Instant;

import org.springframework.data.domain.Persistable;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * Row of the {@code inbox_messages} table: a message already processed, stored in the same transaction as
 * the changes made by its processing. It holds plain values without logic and never leaves the adapter.
 * <p>
 * Rows are only inserted, never updated, so the entity has no version, and it is always new
 * ({@link Persistable}): Spring Data never looks it up by its id to overwrite it ({@code merge}), which
 * would hide a repeated message.
 */
@Entity
@Table(name = "inbox_messages")
class InboxMessageEntity implements Persistable<InboxMessageEntityId> {

	@EmbeddedId
	private InboxMessageEntityId id;

	@Column(name = "processed_at", nullable = false)
	private Instant processedAt;

	/** Required by JPA. */
	protected InboxMessageEntity() {
	}

	public InboxMessageEntity(InboxMessageEntityId id, Instant processedAt) {
		this.id = id;
		this.processedAt = processedAt;
	}

	@Override
	public InboxMessageEntityId getId() {
		return id;
	}

	/** Always {@code true}: a row of the inbox is only inserted, never updated. */
	@Override
	public boolean isNew() {
		return true;
	}

	public Instant getProcessedAt() {
		return processedAt;
	}

}
