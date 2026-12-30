package com.vromero.portfolio.inventory_service.utils.mothers.adjustment;

import java.util.List;
import java.util.Map;

import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustedStock;
import com.vromero.portfolio.inventory_service.adjustment.domain.Adjustment;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentId;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentStatus;
import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.CreatedAt;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.UpdatedAt;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.CreatedAtMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityChangeMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.UpdatedAtMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.VersionMother;

/**
 * Creates {@link Adjustment} instances for tests.
 */
public final class AdjustmentMother {

	private AdjustmentMother() {
	}

	/** A confirmed adjustment of a product. */
	public static Adjustment random() {
		return withStatus(pendingExitOf(2, AdjustedStockMother.withUnits(10, 3)), AdjustmentStatus.CONFIRMED);
	}

	/** A stored pending adjustment, created in the past, of units that leave the stock, already reserved there. */
	public static Adjustment pendingExitOf(int units, AdjustedStock stock) {
		return new Adjustment(AdjustmentIdMother.random(), AdjustmentStatus.PENDING,
				Map.of(stock.productId(), QuantityChangeMother.exitOf(units)), List.of(stock),
				CreatedAtMother.at(InstantMother.past()), UpdatedAtMother.at(InstantMother.past()),
				VersionMother.stored());
	}

	public static Adjustment withId(Adjustment adjustment, AdjustmentId id) {
		return new Adjustment(id, adjustment.status(), adjustment.changes(), adjustment.stocks(),
				adjustment.createdAt(),
				adjustment.updatedAt(), adjustment.version());
	}

	public static Adjustment withStatus(Adjustment adjustment, AdjustmentStatus status) {
		return new Adjustment(adjustment.id(), status, adjustment.changes(), adjustment.stocks(),
				adjustment.createdAt(),
				adjustment.updatedAt(), adjustment.version());
	}

	public static Adjustment withChanges(Adjustment adjustment, Map<ProductId, QuantityChange> changes) {
		return new Adjustment(adjustment.id(), adjustment.status(), changes, adjustment.stocks(),
				adjustment.createdAt(),
				adjustment.updatedAt(), adjustment.version());
	}

	public static Adjustment withStocks(Adjustment adjustment, List<AdjustedStock> stocks) {
		return new Adjustment(adjustment.id(), adjustment.status(), adjustment.changes(), stocks,
				adjustment.createdAt(),
				adjustment.updatedAt(), adjustment.version());
	}

	public static Adjustment withCreatedAt(Adjustment adjustment, CreatedAt createdAt) {
		return new Adjustment(adjustment.id(), adjustment.status(), adjustment.changes(), adjustment.stocks(),
				createdAt, adjustment.updatedAt(), adjustment.version());
	}

	public static Adjustment withUpdatedAt(Adjustment adjustment, UpdatedAt updatedAt) {
		return new Adjustment(adjustment.id(), adjustment.status(), adjustment.changes(), adjustment.stocks(),
				adjustment.createdAt(), updatedAt, adjustment.version());
	}

	/** The change of a single stock. */
	public static Map<ProductId, QuantityChange> changesOf(Stock stock, QuantityChange change) {
		return Map.of(stock.id(), change);
	}

	/** The changes of two stocks. */
	public static Map<ProductId, QuantityChange> changesOf(Stock first, QuantityChange firstChange, Stock second,
			QuantityChange secondChange) {
		return Map.of(first.id(), firstChange, second.id(), secondChange);
	}

}
