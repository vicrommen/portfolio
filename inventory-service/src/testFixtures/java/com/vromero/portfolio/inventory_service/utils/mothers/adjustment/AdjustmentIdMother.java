package com.vromero.portfolio.inventory_service.utils.mothers.adjustment;

import java.util.UUID;

import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentId;
import com.vromero.portfolio.shared_kernel.utils.mothers.IdMother;

/**
 * Creates {@link AdjustmentId} instances and adjustment id inputs for tests. Raw values come from the
 * shared {@link IdMother}, so every identifier in the platform is tested with the same inputs.
 */
public final class AdjustmentIdMother {

	private AdjustmentIdMother() {
	}

	public static AdjustmentId random() {
		return AdjustmentId.of(IdMother.validValue());
	}

	public static AdjustmentId withValue(UUID value) {
		return AdjustmentId.of(value);
	}

	public static UUID validValue() {
		return IdMother.validValue();
	}

	public static UUID nonVersion4Value() {
		return IdMother.nonVersion4Value();
	}

}
