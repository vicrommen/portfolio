package com.vromero.portfolio.order_service.order.infrastructure.api.rest.place;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.order.infrastructure.api.rest.ShippingAddressRequest;
import com.vromero.portfolio.order_service.utils.mothers.order.api.rest.place.PlaceOrderRequestMother;

class PlaceOrderRequestTest {

	@Test
	void keepsTheShippingAddressItWasSent() {
		// Given a request with a shipping address
		PlaceOrderRequest request = PlaceOrderRequestMother.random();

		// When its shipping address is read
		// Then it is the one sent
		assertThat(request.shippingAddressOrEmpty()).isEqualTo(request.shippingAddress());
	}

	@Test
	void hasAnAddressWithEveryPartMissingWhenItWasNotSent() {
		// Given a request without shipping address
		PlaceOrderRequest request = PlaceOrderRequestMother.withoutShippingAddress();

		// When its shipping address is read
		// Then every part is missing, for the domain to reject
		assertThat(request.shippingAddressOrEmpty())
				.isEqualTo(new ShippingAddressRequest(null, null, null, null, null, null));
	}

}
