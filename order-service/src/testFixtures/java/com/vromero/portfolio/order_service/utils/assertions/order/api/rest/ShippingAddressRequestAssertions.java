package com.vromero.portfolio.order_service.utils.assertions.order.api.rest;

import static org.assertj.core.api.Assertions.assertThat;

import com.vromero.portfolio.order_service.order.infrastructure.api.rest.AddressResponse;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.ShippingAddressRequest;

/**
 * Reusable assertions for {@link ShippingAddressRequest}.
 */
public final class ShippingAddressRequestAssertions {

	private ShippingAddressRequestAssertions() {
	}

	/** The address answered is the one requested: every part, the missing optional ones included. */
	public static void assertApplied(ShippingAddressRequest expected, AddressResponse actual) {
		assertThat(actual).isNotNull();
		assertThat(actual.line1()).isEqualTo(expected.line1());
		assertThat(actual.line2()).isEqualTo(expected.line2());
		assertThat(actual.city()).isEqualTo(expected.city());
		assertThat(actual.region()).isEqualTo(expected.region());
		assertThat(actual.postalCode()).isEqualTo(expected.postalCode());
		assertThat(actual.country()).isEqualTo(expected.country());
	}

}
