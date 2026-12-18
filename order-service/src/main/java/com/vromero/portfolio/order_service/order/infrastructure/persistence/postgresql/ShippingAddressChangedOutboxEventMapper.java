package com.vromero.portfolio.order_service.order.infrastructure.persistence.postgresql;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.vromero.portfolio.order_service.order.domain.address.Address;
import com.vromero.portfolio.order_service.order.domain.address.AddressLine2;
import com.vromero.portfolio.order_service.order.domain.address.Region;
import com.vromero.portfolio.order_service.order.domain.event.ShippingAddressChanged;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;

import tools.jackson.databind.json.JsonMapper;

/**
 * Translates {@link ShippingAddressChanged} into a row of the outbox, of type
 * {@code order.shipping-address-changed.v1}: the order and its new address. The optional parts of the
 * address that it does not have are sent as {@code null}.
 */
@Component
class ShippingAddressChangedOutboxEventMapper extends OrderEventMapper<ShippingAddressChanged> {

	ShippingAddressChangedOutboxEventMapper(JsonMapper jsonMapper) {
		super(jsonMapper);
	}

	@Override
	public Class<ShippingAddressChanged> eventType() {
		return ShippingAddressChanged.class;
	}

	@Override
	protected String type() {
		return "order.shipping-address-changed.v1";
	}

	@Override
	protected Object payload(ShippingAddressChanged changed) {
		Map<String, Object> payload = new LinkedHashMap<>();
		payload.put("orderId", changed.orderId().value());
		payload.put("shippingAddress", address(changed.shippingAddress()));
		payload.put("occurredAt", changed.occurredAt());
		return payload;
	}

	private static Map<String, Object> address(Address address) {
		Map<String, Object> json = new LinkedHashMap<>();
		json.put("line1", address.line1().value());
		json.put("line2", ValueUtils.ofNullable(address.line2(), AddressLine2::value));
		json.put("city", address.city().value());
		json.put("region", ValueUtils.ofNullable(address.region(), Region::value));
		json.put("postalCode", address.postalCode().value());
		json.put("country", address.country().code());
		return json;
	}

}
