package com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql;

import java.time.Instant;
import java.util.UUID;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.domain.Persistable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import com.vromero.portfolio.shared_kernel.application.command.Command;
import com.vromero.portfolio.shared_kernel.domain.id.Uuid;

/**
 * Row of the {@code outbox_replies} table: the reply of a command, stored in the same transaction as its changes,
 * for Debezium to publish. Public only to be read by the tests of the microservices.
 * <p>
 * It is always new ({@link Persistable}): rows are never updated, so Spring Data inserts it directly instead of
 * looking it up by its id first.
 */
@Entity
@Table(name = "outbox_replies")
public class OutboxReplyEntity implements Persistable<UUID> {

	@Id
	private UUID id;

	@Column(name = "command_id", nullable = false)
	private UUID commandId;

	@Column(name = "reply_to", nullable = false, length = 249)
	private String replyTo;

	@Column(name = "message_key", nullable = false)
	private String messageKey;

	@Column(nullable = false)
	private String type;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(nullable = false)
	private String payload;

	@Column(name = "occurred_at", nullable = false)
	private Instant occurredAt;

	@Column(name = "trace_parent", length = 55)
	private String traceParent;

	@Column(name = "trace_state", length = 512)
	private String traceState;

	/** Required by JPA. */
	protected OutboxReplyEntity() {
	}

	/** The reply of the given command, sent to where its issuer reads them and with the same key. */
	OutboxReplyEntity(Command<?> command, String type, String payload, Instant occurredAt, TraceContext traceContext) {
		this.id = Uuid.generate();
		this.commandId = command.id();
		this.replyTo = command.replyTo();
		this.messageKey = command.key();
		this.type = type;
		this.payload = payload;
		this.occurredAt = occurredAt;
		this.traceParent = traceContext.traceParent();
		this.traceState = traceContext.traceState();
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

	public UUID getCommandId() {
		return commandId;
	}

	public String getReplyTo() {
		return replyTo;
	}

	public String getMessageKey() {
		return messageKey;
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

	/** The {@code traceparent} of the processing of the command, or {@code null} outside any trace. */
	public String getTraceParent() {
		return traceParent;
	}

	/** The {@code tracestate} of the processing of the command, or {@code null} when it has none. */
	public String getTraceState() {
		return traceState;
	}

}
