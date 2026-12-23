package com.vromero.portfolio.inventory_service.utils.assertions.stock;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.inventory_service.stock.domain.timestamp.CreatedAt;
import com.vromero.portfolio.shared_kernel.utils.assertions.InstantsAssertions;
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

	public static void assertRejectedAsFuture(Instant value, ThrowingCallable creation) {
		InstantsAssertions.assertRejectedAsFuture("createdAt", value, creation);
	}

}
