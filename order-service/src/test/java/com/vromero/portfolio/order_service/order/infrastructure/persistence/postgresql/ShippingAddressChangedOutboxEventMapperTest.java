package com.vromero.portfolio.order_service.order.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.order_service.utils.assertions.order.outbox.OrderOutboxEventAssertions.assertShippingAddressChanged;

import java.time.Clock;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.address.Address;
import com.vromero.portfolio.order_service.order.domain.event.OrderEvent;
import com.vromero.portfolio.order_service.order.domain.event.ShippingAddressChanged;
import com.vromero.portfolio.order_service.utils.mothers.order.AddressMother;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderMother;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

import tools.jackson.databind.json.JsonMapper;

class ShippingAddressChangedOutboxEventMapperTest {

	private final Clock clock = InstantMother.fixedClock();

	private final ShippingAddressChangedOutboxEventMapper mapper =
			new ShippingAddressChangedOutboxEventMapper(JsonMapper.builder().build());

	@Test
	void translatesTheNewAddressWithEveryPart() {
		// Given the shipping address of an order changed to one with every optional part
		Result<Order, OrderEvent> changed = changed(AddressMother.inSpain());

		// When its event is translated
		OutboxEventEntity event = mapper.toOutboxEvent((ShippingAddressChanged) changed.event().orElseThrow());

		// Then it is an order.shipping-address-changed.v1 event of the order, with the new address
		assertShippingAddressChanged(changed.value(), event);
	}

	@Test
	void translatesTheMissingPartsOfTheNewAddressAsNull() {
		// Given the shipping address of an order changed to one without its optional parts
		Result<Order, OrderEvent> changed = changed(AddressMother.inSpainWithoutOptionalParts());

		// When its event is translated
		OutboxEventEntity event = mapper.toOutboxEvent((ShippingAddressChanged) changed.event().orElseThrow());

		// Then the parts it does not have are sent as null
		assertShippingAddressChanged(changed.value(), event);
	}

	/** The result of changing the address of an order shipped to France to the given one. */
	private Result<Order, OrderEvent> changed(Address newAddress) {
		Order order = OrderMother.withShippingAddress(OrderMother.random(), AddressMother.inFrance());
		return order.changeShippingAddress(order.version(), newAddress, clock);
	}

}
