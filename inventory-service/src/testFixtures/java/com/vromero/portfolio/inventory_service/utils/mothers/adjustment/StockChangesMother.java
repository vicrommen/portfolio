package com.vromero.portfolio.inventory_service.utils.mothers.adjustment;

import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustedStock;
import com.vromero.portfolio.inventory_service.adjustment.domain.change.StockChanges;
import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.ProductIdMother;

/**
 * Creates {@link StockChanges} instances for tests, and the raw changes that they are created from.
 */
public final class StockChangesMother {

	private StockChangesMother() {
	}

	/** The change of a single stock. */
	public static StockChanges of(Stock stock, int change) {
		return StockChanges.of(Map.of(stock.id().value(), change));
	}

	/** The changes of two stocks. */
	public static StockChanges of(Stock first, int firstChange, Stock second, int secondChange) {
		return StockChanges.of(Map.of(first.id().value(), firstChange, second.id().value(), secondChange));
	}

	/** The given changes, by product. */
	public static StockChanges of(Map<ProductId, Integer> changes) {
		return StockChanges.of(changes.entrySet().stream()
				.collect(Collectors.toMap(change -> change.getKey().value(), Map.Entry::getValue)));
	}

	/** The change of some units that leave a single stock. */
	public static StockChanges exitOf(Stock stock, int units) {
		return StockChanges.exitsOf(Map.of(stock.id().value(), units));
	}

	/** The change of some units that leave a single stock, as an adjustment sees it. */
	public static StockChanges exitOf(AdjustedStock stock, int units) {
		return StockChanges.exitsOf(Map.of(stock.productId().value(), units));
	}

	/** Raw changes with one whose product is missing. */
	public static Map<UUID, Integer> withoutProduct() {
		return Collections.singletonMap(null, 1);
	}

	/** Raw changes with a product whose change is missing. */
	public static Map<UUID, Integer> withoutChange() {
		return Collections.singletonMap(ProductIdMother.validValue(), null);
	}

}
