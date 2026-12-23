package com.vromero.portfolio.inventory_service.utils.mothers.stock;

import java.util.UUID;

import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovementId;
import com.vromero.portfolio.shared_kernel.utils.mothers.IdMother;

/**
 * Creates {@link StockMovementId} instances and movement id inputs for tests. Raw values come from the
 * shared {@link IdMother}, so every identifier in the platform is tested with the same inputs.
 */
public final class StockMovementIdMother {

	private StockMovementIdMother() {
	}

	public static StockMovementId random() {
		return StockMovementId.of(IdMother.validValue());
	}

	public static StockMovementId withValue(UUID value) {
		return StockMovementId.of(value);
	}

	public static UUID validValue() {
		return IdMother.validValue();
	}

	public static UUID nonVersion4Value() {
		return IdMother.nonVersion4Value();
	}

}
