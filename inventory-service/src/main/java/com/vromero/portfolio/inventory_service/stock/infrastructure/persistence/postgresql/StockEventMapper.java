package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import com.vromero.portfolio.inventory_service.stock.domain.event.StockEvent;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventMapper;

import tools.jackson.databind.json.JsonMapper;

/**
 * Base of the mappers of the events of the stock into rows of the outbox: fills what every event of
 * the stock shares (the aggregate type, the id of its product, which identifies the stock, and the
 * moment it happened) and writes the payload as JSON. Each subclass provides only the type of its event
 * and its payload.
 *
 * @param <E> type of the event of the stock it translates
 */
abstract class StockEventMapper<E extends StockEvent> implements OutboxEventMapper<E> {

	private static final String AGGREGATE_TYPE = "stock";

	private final JsonMapper jsonMapper;

	protected StockEventMapper(JsonMapper jsonMapper) {
		this.jsonMapper = jsonMapper;
	}

	@Override
	public final OutboxEventEntity toOutboxEvent(E event) {
		return new OutboxEventEntity(AGGREGATE_TYPE, event.productId().value(), type(),
				jsonMapper.writeValueAsString(payload(event)), event.occurredAt());
	}

	/**
	 * Name of the type of the event, with its version (for example, {@code stock.registered.v1}). A
	 * literal, never the name of the class, so renaming the event does not change what consumers receive.
	 * Its version changes only when a change breaks them.
	 */
	protected abstract String type();

	/** The integration event published for the given event, written as JSON. */
	protected abstract Object payload(E event);

}
