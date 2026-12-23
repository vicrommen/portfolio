package com.vromero.portfolio.inventory_service.utils.assertions.stock;

import java.util.UUID;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovementId;
import com.vromero.portfolio.shared_kernel.utils.assertions.IdAssertions;

/**
 * Reusable assertions for {@link StockMovementId}. The generic identifier checks and rejection messages
 * come from the shared {@link IdAssertions}.
 */
public final class StockMovementIdAssertions {

	private StockMovementIdAssertions() {
	}

	public static void assertEquals(StockMovementId expected, StockMovementId actual) {
		IdAssertions.assertEquals(expected, actual);
	}

	public static void assertCreatedFrom(UUID expectedValue, StockMovementId actual) {
		IdAssertions.assertCreatedFrom(expectedValue, actual);
	}

	public static void assertRejectedAsNotVersion4(UUID value, ThrowingCallable creation) {
		IdAssertions.assertRejectedAsNotVersion4("movementId", value, creation);
	}

}
