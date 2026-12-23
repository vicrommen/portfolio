package com.vromero.portfolio.inventory_service.utils.assertions.stock;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.inventory_service.stock.domain.timestamp.CreatedAt;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.UpdatedAt;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.UpdatedBeforeCreatedException;
import com.vromero.portfolio.shared_kernel.utils.assertions.InstantsAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions;

/**
 * Reusable assertions for {@link UpdatedAt}. The generic rejection messages come from the shared
 * assertions.
 */
public final class UpdatedAtAssertions {

	private UpdatedAtAssertions() {
	}

	public static void assertEquals(UpdatedAt expected, UpdatedAt actual) {
		ValueObjectAssertions.assertEquals(expected, actual);
	}

	public static void assertCreatedFrom(Instant expectedValue, UpdatedAt actual) {
		assertThat(actual.value()).isEqualTo(expectedValue);
	}

	public static void assertRejectedAsFuture(Instant value, ThrowingCallable creation) {
		InstantsAssertions.assertRejectedAsFuture("updatedAt", value, creation);
	}

	public static void assertRejectedAsBeforeCreation(UpdatedAt updatedAt, CreatedAt createdAt,
			ThrowingCallable validation) {
		ValueObjectAssertions.assertRejected(UpdatedBeforeCreatedException.class, UpdatedBeforeCreatedException.CODE, "updatedAt",
				"updatedAt must not be before createdAt: " + updatedAt.value() + " is before " + createdAt.value(),
				validation);
	}

}
