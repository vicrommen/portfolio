package com.vromero.portfolio.order_service.utils.assertions.order;

import static org.assertj.core.api.Assertions.assertThat;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.order_service.order.domain.address.InvalidPostalCodeException;
import com.vromero.portfolio.order_service.order.domain.address.PostalCode;
import com.vromero.portfolio.shared_kernel.utils.assertions.TextAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions;

/**
 * Reusable assertions for {@link PostalCode}.
 */
public final class PostalCodeAssertions {

	private PostalCodeAssertions() {
	}

	public static void assertEquals(PostalCode expected, PostalCode actual) {
		ValueObjectAssertions.assertEquals(expected, actual);
	}

	public static void assertHasValue(String expectedValue, PostalCode actual) {
		assertThat(actual.value()).isEqualTo(expectedValue);
		assertThat(actual.toString()).isEqualTo(expectedValue);
	}

	public static void assertRejectedAsBlank(ThrowingCallable creation) {
		TextAssertions.assertRejectedAsBlank("postalCode", creation);
	}

	public static void assertRejectedAsMalformed(String value, ThrowingCallable creation) {
		ValueObjectAssertions.assertRejected(InvalidPostalCodeException.class, InvalidPostalCodeException.CODE, "postalCode",
				"postalCode is not a valid postal code: " + value, creation);
	}

}
