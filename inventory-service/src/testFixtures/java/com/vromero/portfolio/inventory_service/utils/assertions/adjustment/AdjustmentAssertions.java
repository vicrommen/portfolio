package com.vromero.portfolio.inventory_service.utils.assertions.adjustment;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.inventory_service.adjustment.domain.Adjustment;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentId;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentStatus;
import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;
import com.vromero.portfolio.shared_kernel.utils.assertions.ListsAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValidationsAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions;

/**
 * Reusable assertions for {@link Adjustment}.
 */
public final class AdjustmentAssertions {

	private AdjustmentAssertions() {
	}

	public static void assertCreatedFrom(AdjustmentId id, AdjustmentStatus status,
			Map<ProductId, QuantityChange> changes, Adjustment actual) {
		assertThat(actual.id()).isEqualTo(id);
		assertThat(actual.status()).isEqualTo(status);
		assertThat(actual.changes()).isEqualTo(changes);
	}

	/** Both are the same adjustment, whatever their state. */
	public static void assertSameAdjustment(Adjustment expected, Adjustment actual) {
		ValueObjectAssertions.assertEquals(expected, actual);
	}

	public static void assertAnotherAdjustment(Adjustment unexpected, Adjustment actual) {
		ValueObjectAssertions.assertNotEquals(unexpected, actual);
	}

	public static void assertRejectedAsMissing(String part, ThrowingCallable creation) {
		ValidationsAssertions.assertRejectedAsNull(part, creation);
	}

	public static void assertRejectedAsWithoutChanges(ThrowingCallable creation) {
		ListsAssertions.assertRejectedAsEmpty("changes", creation);
	}

}
