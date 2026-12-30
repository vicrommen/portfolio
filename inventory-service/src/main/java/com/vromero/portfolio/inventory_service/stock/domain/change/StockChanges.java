package com.vromero.portfolio.inventory_service.stock.domain.change;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.StockNotFoundException;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovement;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;
import com.vromero.portfolio.shared_kernel.domain.Validations;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.list.Lists;

/**
 * The changes that one operation makes to the stocks of several products: one change for each product.
 * <p>
 * Invariant: at least one change, and no product or change is missing.
 */
public final class StockChanges {

	private static final String CHANGES = "changes";
	private static final String PRODUCT_ID = "productId";
	private static final String CHANGE = "change";

	private final Map<ProductId, QuantityChange> changesByProduct;

	private StockChanges(Map<ProductId, QuantityChange> changesByProduct) {
		this.changesByProduct = changesByProduct;
	}

	/**
	 * The given changes, by the id of their product: positive when units enter, negative when they leave.
	 *
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if there are no changes, or a
	 * product or its change is missing or invalid
	 */
	public static StockChanges of(Map<UUID, Integer> changes) {
		return of(changes, QuantityChange::of);
	}

	/**
	 * The changes of the given units leaving the stocks, by the id of their product. The units are positive
	 * numbers.
	 *
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if there are no units, or a
	 * product or its units are missing or invalid
	 */
	public static StockChanges exitsOf(Map<UUID, Integer> units) {
		return of(units, leaving -> QuantityChange.of(-leaving));
	}

	private static StockChanges of(Map<UUID, Integer> changes, Function<Integer, QuantityChange> toChange) {
		Validations.requireNonNull(ValueUtils.of(CHANGES, changes));
		Lists.requireNotEmpty(ValueUtils.of(CHANGES, new ArrayList<>(changes.keySet())));

		Map<ProductId, QuantityChange> changesByProduct = new LinkedHashMap<>();
		changes.forEach((productId, change) -> changesByProduct.put(
				Validations.requireNonNull(ValueUtils.of(PRODUCT_ID, ProductId.of(productId))),
				Validations.requireNonNull(ValueUtils.of(CHANGE, ValueUtils.ofNullable(change, toChange)))));
		return new StockChanges(changesByProduct);
	}

	/** The products whose stocks change. */
	public Set<ProductId> productIds() {
		return Set.copyOf(changesByProduct.keySet());
	}

	/** The change of the given stock, which must be of one of the products. */
	public QuantityChange changeOf(Stock stock) {
		return changeOf(stock.id());
	}

	/** The change of the given product, which must be one of those that change. */
	public QuantityChange changeOf(ProductId productId) {
		return changesByProduct.get(productId);
	}

	/** Runs the action with each product and its change. */
	public void forEach(BiConsumer<ProductId, QuantityChange> action) {
		changesByProduct.forEach(action);
	}

	/**
	 * Validates that the stock of every product is among the given ones, found by {@link #productIds()}.
	 *
	 * @throws StockNotFoundException with the products without stock, if there are any
	 */
	public void validateEveryProductHasStock(List<Stock> stocks) {
		validateEveryProductIsIn(stocks.stream().map(Stock::id).toList());
	}

	/**
	 * Validates that every product is among the given ones, which have a stock.
	 *
	 * @throws StockNotFoundException with the products without stock, if there are any
	 */
	public void validateEveryProductIsIn(List<ProductId> productsWithStock) {
		Set<ProductId> missing = new LinkedHashSet<>(changesByProduct.keySet());
		productsWithStock.forEach(missing::remove);
		if (!missing.isEmpty()) {
			throw new StockNotFoundException(missing);
		}
	}

	/** Whether the movements of an operation, one for each product, made exactly these changes. */
	public boolean matches(List<StockMovement> movements) {
		return changesByProduct.equals(movements.stream()
				.collect(Collectors.toMap(StockMovement::productId, StockMovement::change)));
	}

	@Override
	public boolean equals(Object other) {
		return other instanceof StockChanges that && changesByProduct.equals(that.changesByProduct);
	}

	@Override
	public int hashCode() {
		return changesByProduct.hashCode();
	}

	@Override
	public String toString() {
		return changesByProduct.toString();
	}

}
