package com.vromero.portfolio.order_service.utils.assertions.order;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.order_service.order.domain.timestamp.CreatedAt;
import com.vromero.portfolio.shared_kernel.utils.assertions.InstantsAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValidationsAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions;

/**
 * Reusable assertions for {@link CreatedAt}. The generic rejection messages come from the shared
 * assertions.
 */
public final class CreatedAtAssertions {

	private CreatedAtAssertions() {
	}

	public static void assertEquals(CreatedAt expected, CreatedAt actual) {
		ValueObjectAssertions.assertEquals(expected, actual);
	}

	public static void assertCreatedFrom(Instant expectedValue, CreatedAt actual) {
		assertThat(actual.value()).isEqualTo(expectedValue);
	}

	public static void assertRejectedAsNull(ThrowingCallable creation) {
		ValidationsAssertions.assertRejectedAsNull("createdAt", creation);
	}

	public static void assertRejectedAsFuture(Instant value, ThrowingCallable creation) {
		InstantsAssertions.assertRejectedAsFuture("createdAt", value, creation);
	}

}
