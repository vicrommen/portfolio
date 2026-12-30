package com.vromero.portfolio.inventory_service.utils.mothers.adjustment;

import java.util.Map;

import com.vromero.portfolio.inventory_service.adjustment.domain.Adjustment;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentId;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentStatus;
import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.ProductIdMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityChangeMother;

/**
 * Creates {@link Adjustment} instances for tests.
 */
public final class AdjustmentMother {

	private AdjustmentMother() {
	}

	/** A confirmed adjustment of two products. */
	public static Adjustment random() {
		return new Adjustment(AdjustmentIdMother.random(), AdjustmentStatus.CONFIRMED, randomChanges());
	}

	public static Adjustment withId(Adjustment adjustment, AdjustmentId id) {
		return new Adjustment(id, adjustment.status(), adjustment.changes());
	}

	public static Adjustment withStatus(Adjustment adjustment, AdjustmentStatus status) {
		return new Adjustment(adjustment.id(), status, adjustment.changes());
	}

	public static Adjustment withChanges(Adjustment adjustment, Map<ProductId, QuantityChange> changes) {
		return new Adjustment(adjustment.id(), adjustment.status(), changes);
	}

	/** The changes of two products. */
	public static Map<ProductId, QuantityChange> randomChanges() {
		return Map.of(ProductIdMother.random(), QuantityChangeMother.random(), ProductIdMother.random(),
				QuantityChangeMother.random());
	}

}
