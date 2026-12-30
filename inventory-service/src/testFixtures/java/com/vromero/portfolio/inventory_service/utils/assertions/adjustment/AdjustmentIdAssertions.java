package com.vromero.portfolio.inventory_service.utils.assertions.adjustment;

import java.util.UUID;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentId;
import com.vromero.portfolio.shared_kernel.utils.assertions.IdAssertions;

/**
 * Reusable assertions for {@link AdjustmentId}. The generic identifier checks and rejection messages
 * come from the shared {@link IdAssertions}.
 */
public final class AdjustmentIdAssertions {

	private AdjustmentIdAssertions() {
	}

	public static void assertEquals(AdjustmentId expected, AdjustmentId actual) {
		IdAssertions.assertEquals(expected, actual);
	}

	public static void assertCreatedFrom(UUID expectedValue, AdjustmentId actual) {
		IdAssertions.assertCreatedFrom(expectedValue, actual);
	}

	public static void assertRejectedAsNotVersion4(UUID value, ThrowingCallable creation) {
		IdAssertions.assertRejectedAsNotVersion4("adjustmentId", value, creation);
	}

}
