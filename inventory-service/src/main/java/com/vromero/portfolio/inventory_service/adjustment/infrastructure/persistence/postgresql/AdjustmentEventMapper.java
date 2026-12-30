package com.vromero.portfolio.inventory_service.adjustment.infrastructure.persistence.postgresql;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.vromero.portfolio.inventory_service.adjustment.domain.event.AdjustmentEvent;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventMapper;

import tools.jackson.databind.json.JsonMapper;

/**
 * Base of the mappers of the events of the adjustment into rows of the outbox: fills what every event of the
 * adjustment shares (the aggregate type, its id and the moment it happened) and writes the payload as JSON. Each
 * subclass provides only the type of its event and its payload.
 *
 * @param <E> type of the event of the adjustment it translates
 */
abstract class AdjustmentEventMapper<E extends AdjustmentEvent> implements OutboxEventMapper<E> {

	private static final String AGGREGATE_TYPE = "adjustment";

	private final JsonMapper jsonMapper;

	protected AdjustmentEventMapper(JsonMapper jsonMapper) {
		this.jsonMapper = jsonMapper;
	}

	@Override
	public final OutboxEventEntity toOutboxEvent(E event) {
		return new OutboxEventEntity(AGGREGATE_TYPE, event.adjustmentId().value(), type(),
				jsonMapper.writeValueAsString(payload(event)), event.occurredAt());
	}

	/**
	 * Name of the type of the event, with its version (for example, {@code adjustment.reserved.v1}). A literal,
	 * never the name of the class, so renaming the event does not change what consumers receive. Its version
	 * changes only when a change breaks them.
	 */
	protected abstract String type();

	/** The integration event published for the given event, written as JSON. */
	protected abstract Object payload(E event);

	/** The change of each product of the event, sent in the same way by every event. */
	protected final List<Map<String, Object>> changesOf(E event) {
		List<Map<String, Object>> changes = new ArrayList<>();
		event.changes().forEach((productId, change) -> changes
				.add(Map.of("productId", productId.value(), "change", change.value())));
		return changes;
	}

}
