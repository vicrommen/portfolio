package com.vromero.portfolio.order_service.utils.assertions.order.api.rest;

import static org.assertj.core.api.Assertions.assertThat;

import com.vromero.portfolio.order_service.order.domain.address.Address;
import com.vromero.portfolio.order_service.order.domain.address.AddressLine2;
import com.vromero.portfolio.order_service.order.domain.address.Region;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.AddressResponse;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;

/**
 * Reusable assertions for {@link AddressResponse}.
 */
public final class AddressResponseAssertions {

	private AddressResponseAssertions() {
	}

	/**
	 * The response represents the address: the value of every part, {@code null} for the optional
	 * parts the address does not have, and the code of the country.
	 */
	public static void assertRepresents(Address expected, AddressResponse actual) {
		assertThat(actual).isNotNull();
		assertThat(actual.line1()).isEqualTo(expected.line1().value());
		assertThat(actual.line2()).isEqualTo(ValueUtils.ofNullable(expected.line2(), AddressLine2::value));
		assertThat(actual.city()).isEqualTo(expected.city().value());
		assertThat(actual.region()).isEqualTo(ValueUtils.ofNullable(expected.region(), Region::value));
		assertThat(actual.postalCode()).isEqualTo(expected.postalCode().value());
		assertThat(actual.country()).isEqualTo(expected.country().code());
	}

	public static void assertHasNoOptionalParts(AddressResponse actual) {
		assertThat(actual.line2()).isNull();
		assertThat(actual.region()).isNull();
	}

}
