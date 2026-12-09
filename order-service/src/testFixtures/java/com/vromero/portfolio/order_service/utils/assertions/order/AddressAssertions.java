package com.vromero.portfolio.order_service.utils.assertions.order;

import static org.assertj.core.api.Assertions.assertThat;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.order_service.order.domain.address.Address;
import com.vromero.portfolio.order_service.order.domain.address.PostalCode;
import com.vromero.portfolio.order_service.order.domain.address.ShippingCountry;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValidationsAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions;

/**
 * Reusable assertions for {@link Address}.
 */
public final class AddressAssertions {

	private AddressAssertions() {
	}

	public static void assertEquals(Address expected, Address actual) {
		ValueObjectAssertions.assertEquals(expected, actual);
	}

	public static void assertNotEquals(Address unexpected, Address actual) {
		ValueObjectAssertions.assertNotEquals(unexpected, actual);
	}

	public static void assertHasNoOptionalParts(Address actual) {
		assertThat(actual.line2()).isNull();
		assertThat(actual.region()).isNull();
	}

	public static void assertRejectedAsMissing(String part, ThrowingCallable creation) {
		ValidationsAssertions.assertRejectedAsNull(part, creation);
	}

	public static void assertRejectedAsInvalidPostalCode(ShippingCountry country, PostalCode postalCode,
			ThrowingCallable creation) {
		ShippingCountryAssertions.assertRejectedAsInvalidPostalCode(country, postalCode, creation);
	}

}
