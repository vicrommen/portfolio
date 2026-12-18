package com.vromero.portfolio.order_service.order.infrastructure.persistence.postgresql;

import java.util.LinkedHashMap;
import java.util.Map;

import com.vromero.portfolio.order_service.order.domain.address.Address;
import com.vromero.portfolio.order_service.order.domain.address.AddressLine2;
import com.vromero.portfolio.order_service.order.domain.address.Region;
import com.vromero.portfolio.order_service.order.domain.event.OrderEvent;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.money.Money;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventMapper;

import tools.jackson.databind.json.JsonMapper;

/**
 * Base of the mappers of the events of the order into rows of the outbox: fills what every event of
 * the order shares (the aggregate type, the id of the order and the moment it happened) and writes the
 * payload as JSON. Each subclass provides only the type of its event and its payload, built with the
 * parts shared by several events ({@link #address} and {@link #money}), so they are sent the same way.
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

	/** An address, with {@code null} for the optional parts it does not have. */
	protected static Map<String, Object> address(Address address) {
		Map<String, Object> json = new LinkedHashMap<>();
		json.put("line1", address.line1().value());
		json.put("line2", ValueUtils.ofNullable(address.line2(), AddressLine2::value));
		json.put("city", address.city().value());
		json.put("region", ValueUtils.ofNullable(address.region(), Region::value));
		json.put("postalCode", address.postalCode().value());
		json.put("country", address.country().code());
		return json;
	}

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
