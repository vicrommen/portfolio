package com.vromero.portfolio.order_service.order.infrastructure.persistence.postgresql;

import com.vromero.portfolio.order_service.order.domain.event.OrderEvent;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventMapper;

import tools.jackson.databind.json.JsonMapper;

/**
 * Base of the mappers of the events of the order into rows of the outbox: fills what every event of
 * the order shares (the aggregate type, the id of the order and the moment it happened) and writes the
 * payload as JSON. Each subclass provides only the type of its event and its payload.
 *
 * @param <E> type of the event of the order it translates
 */
abstract class OrderEventMapper<E extends OrderEvent> implements OutboxEventMapper<E> {

	private static final String AGGREGATE_TYPE = "order";

	private final JsonMapper jsonMapper;

	protected OrderEventMapper(JsonMapper jsonMapper) {
		this.jsonMapper = jsonMapper;
	}

	@Override
	public final OutboxEventEntity toOutboxEvent(E event) {
		return new OutboxEventEntity(AGGREGATE_TYPE, event.orderId().value(), type(),
				jsonMapper.writeValueAsString(payload(event)), event.occurredAt());
	}

	/**
	 * Name of the type of the event, with its version (for example, {@code order.placed.v1}). A literal,
	 * never the name of the class, so renaming the event does not change what consumers receive. Its
	 * version changes only when a change breaks them.
	 */
	protected abstract String type();

	/** The integration event published for the given event, written as JSON. */
	protected abstract Object payload(E event);

}
