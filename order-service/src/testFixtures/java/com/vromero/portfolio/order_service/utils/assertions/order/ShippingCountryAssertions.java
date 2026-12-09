package com.vromero.portfolio.order_service.utils.assertions.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.order_service.order.domain.address.InvalidPostalCodeException;
import com.vromero.portfolio.order_service.order.domain.address.PostalCode;
import com.vromero.portfolio.order_service.order.domain.address.ShippingCountry;
import com.vromero.portfolio.order_service.order.domain.address.UnsupportedCountryException;
import com.vromero.portfolio.shared_kernel.utils.assertions.TextAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions;

/**
 * Reusable assertions for {@link ShippingCountry}.
 */
public final class ShippingCountryAssertions {

	private ShippingCountryAssertions() {
	}

	public static void assertIs(ShippingCountry expected, ShippingCountry actual) {
		assertThat(actual).isSameAs(expected);
	}

	public static void assertValidPostalCode(PostalCode postalCode, ShippingCountry actual) {
		assertThatNoException()
				.as("%s validates postal code %s", actual, postalCode)
				.isThrownBy(() -> actual.validatePostalCode(postalCode));
	}

	public static void assertRejectedAsInvalidPostalCode(ShippingCountry country, PostalCode postalCode,
			ThrowingCallable creation) {
		ValueObjectAssertions.assertRejected(InvalidPostalCodeException.class, InvalidPostalCodeException.CODE, "postalCode",
				"postalCode is not valid for " + country.code() + ": " + postalCode, creation);
	}

	public static void assertRejectedAsUnsupported(String code, ThrowingCallable creation) {
		ValueObjectAssertions.assertRejected(UnsupportedCountryException.class, UnsupportedCountryException.CODE, "country",
				"country is not supported for shipping: " + code, creation);
	}

	public static void assertRejectedAsBlank(ThrowingCallable creation) {
		TextAssertions.assertRejectedAsBlank("country", creation);
	}

}
