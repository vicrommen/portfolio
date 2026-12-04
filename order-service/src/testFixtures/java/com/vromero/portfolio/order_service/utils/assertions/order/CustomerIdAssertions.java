package com.vromero.portfolio.order_service.utils.assertions.order;

import java.util.UUID;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.order_service.order.domain.CustomerId;
import com.vromero.portfolio.shared_kernel.utils.assertions.IdAssertions;

/**
 * Reusable assertions for {@link CustomerId}. The generic identifier checks and rejection messages
 * come from the shared {@link IdAssertions}.
 */
public final class CustomerIdAssertions {

	private CustomerIdAssertions() {
	}

	public static void assertEquals(CustomerId expected, CustomerId actual) {
		IdAssertions.assertEquals(expected, actual);
	}

	public static void assertCreatedFrom(UUID expectedValue, CustomerId actual) {
		IdAssertions.assertCreatedFrom(expectedValue, actual);
	}

	public static void assertRejectedAsNull(ThrowingCallable creation) {
		IdAssertions.assertRejectedAsNull("customerId", creation);
	}

	public static void assertRejectedAsNotVersion4(UUID value, ThrowingCallable creation) {
		IdAssertions.assertRejectedAsNotVersion4("customerId", value, creation);
	}

}
