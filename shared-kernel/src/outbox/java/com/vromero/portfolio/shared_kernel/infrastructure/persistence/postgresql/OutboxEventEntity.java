package com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.springframework.data.domain.Persistable;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import com.vromero.portfolio.shared_kernel.domain.id.Uuid;

/**
 * Row of the {@code outbox_events} table: an event stored in the same transaction as the change of the
 * aggregate that emitted it, for Debezium to publish (ADR-0060). It holds plain values without logic.
 * Public, so each microservice builds it from its domain events with an {@link OutboxEventMapper}.
 * <p>
 * The payload is the integration event already written as JSON, stored as it is in a {@code JSONB}
 * column. Rows are only inserted, never updated, so the entity has no version. Its id is a new version 4
 * UUID, like the identifiers of the aggregates, generated when it is built.
 * <p>
 * It is always new ({@link Persistable}): rows are never updated, so Spring Data inserts it directly
 * ({@code persist}) instead of looking it up by its id first ({@code merge}).
 */
@Entity
@Table(name = "outbox_events")
public class OutboxEventEntity implements Persistable<UUID> {

	@Id
	private UUID id;

	@Column(name = "aggregate_type", nullable = false, length = 100)
	private String aggregateType;

	@Column(name = "aggregate_id", nullable = false)
	private UUID aggregateId;

	@Column(nullable = false)
	private String type;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(nullable = false)
	private String payload;

	@Column(name = "occurred_at", nullable = false)
	private Instant occurredAt;

	/** Required by JPA. */
	protected OutboxEventEntity() {
	}

	public OutboxEventEntity(String aggregateType, UUID aggregateId, String type, String payload,
			Instant occurredAt) {
		this.id = Uuid.generate();
		this.aggregateType = aggregateType;
		this.aggregateId = aggregateId;
		this.type = type;
		this.payload = payload;
		this.occurredAt = occurredAt;
	}

	@Override
	public UUID getId() {
		return id;
	}

	/** Always {@code true}: a row of the outbox is only inserted, never updated. */
	@Override
	public boolean isNew() {
		return true;
	}

	public String getAggregateType() {
		return aggregateType;
	}

	public UUID getAggregateId() {
		return aggregateId;
	}

	public String getType() {
		return type;
	}

	public String getPayload() {
		return payload;
	}

	public Instant getOccurredAt() {
		return occurredAt;
	}

}
