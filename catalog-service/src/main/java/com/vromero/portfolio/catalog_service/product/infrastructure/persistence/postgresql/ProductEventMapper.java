package com.vromero.portfolio.catalog_service.product.infrastructure.persistence.postgresql;

import java.util.LinkedHashMap;
import java.util.Map;

import com.vromero.portfolio.catalog_service.product.domain.event.ProductEvent;
import com.vromero.portfolio.shared_kernel.domain.money.Money;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventMapper;

import tools.jackson.databind.json.JsonMapper;

/**
 * Base of the mappers of the events of the product into rows of the outbox: fills what every event of
 * the product shares (the aggregate type, the id of the product and the moment it happened) and writes
 * the payload as JSON. Each subclass provides only the type of its event and its payload, built with the
 * part shared by several events ({@link #money}), so it is sent the same way.
 *
 * @param <E> type of the event of the product it translates
 */
abstract class ProductEventMapper<E extends ProductEvent> implements OutboxEventMapper<E> {

	private static final String AGGREGATE_TYPE = "product";

	private final JsonMapper jsonMapper;

	protected ProductEventMapper(JsonMapper jsonMapper) {
		this.jsonMapper = jsonMapper;
	}

	@Override
	public final OutboxEventEntity toOutboxEvent(E event) {
		return new OutboxEventEntity(AGGREGATE_TYPE, event.productId().value(), type(),
				jsonMapper.writeValueAsString(payload(event)), event.occurredAt());
	}

	/**
	 * Name of the type of the event, with its version (for example, {@code product.created.v1}). A
	 * literal, never the name of the class, so renaming the event does not change what consumers receive.
	 * Its version changes only when a change breaks them.
	 */
	protected abstract String type();

	/** The integration event published for the given event, written as JSON. */
	protected abstract Object payload(E event);

	/**
	 * An amount of money: its amount as text in plain notation, so the message does not depend on how the
	 * JSON mapper writes decimals, and the ISO 4217 code of its currency.
	 */
	protected static Map<String, Object> money(Money money) {
		Map<String, Object> json = new LinkedHashMap<>();
		json.put("amount", money.amount().toPlainString());
		json.put("currency", money.currency().getCurrencyCode());
		return json;
	}

}
