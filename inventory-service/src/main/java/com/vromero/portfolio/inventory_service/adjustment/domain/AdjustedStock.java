package com.vromero.portfolio.inventory_service.adjustment.domain;

import static com.vromero.portfolio.shared_kernel.domain.Validations.requireNonNull;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.AvailableQuantity;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.Quantity;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.ReservedQuantity;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;

/**
 * The stock of a product as an adjustment sees it: an entity of the adjustment, with only the units that it
 * changes. Its operations are visible only to this package, so the units of a stock change only through an
 * adjustment.
 * <p>
 * Immutable: every change returns a new instance.
 * <p>
 * Invariants: every part is mandatory, and the units reserved are not more than the units in stock.
 * <p>
 * It has no version: its row is locked from the moment it is loaded, so nobody else can change it meanwhile.
 * <p>
 * Adjusted stocks are equal by identity: two instances of the same product are the same stock, whatever their
 * units.
 */
public record AdjustedStock(ProductId productId, Quantity quantity, ReservedQuantity reserved) {

	private static final String PRODUCT_ID = "productId";
	private static final String QUANTITY = "quantity";
	private static final String RESERVED = "reserved";

	public AdjustedStock {
		requireNonNull(ValueUtils.of(PRODUCT_ID, productId));
		requireNonNull(ValueUtils.of(QUANTITY, quantity));
		requireNonNull(ValueUtils.of(RESERVED, reserved));
		reserved.validateNotAbove(quantity);
	}

	/** The given stock as an adjustment sees it. */
	static AdjustedStock of(Stock stock) {
		return new AdjustedStock(stock.id(), stock.quantity(), stock.reserved());
	}

	/** The units that can be taken from the stock: those it has without the reserved ones. */
	public AvailableQuantity available() {
		return AvailableQuantity.of(quantity, reserved);
	}

	/**
	 * Changes the units in stock: more if they enter, fewer if they leave. The reserved ones stay the same.
	 *
	 * @throws InsufficientStockException if more units leave than the available ones
	 * @throws StockQuantityLimitExceededException if more units enter than the stock can hold
	 */
	AdjustedStock adjust(QuantityChange change) {
		validateAvailable(change);
		if (quantity.isExceededBy(change)) {
			throw new StockQuantityLimitExceededException(productId, quantity, change);
		}
		return new AdjustedStock(productId, quantity.apply(change), reserved);
	}

	/**
	 * Reserves the units that leave: they stay in stock, but are no longer available.
	 *
	 * @throws AdjustmentNotAnExitException if the units enter: only those that leave are reserved
	 * @throws InsufficientStockException if there are more units than the available ones
	 */
	AdjustedStock reserve(QuantityChange change) {
		if (!change.isExit()) {
			throw new AdjustmentNotAnExitException(change);
		}
		validateAvailable(change);
		return new AdjustedStock(productId, quantity, reserved.reserve(change));
	}

	/**
	 * Takes from the stock the units of a change that was reserved before: they are neither in it nor reserved
	 * any more, so the available ones stay the same.
	 */
	AdjustedStock confirm(QuantityChange change) {
		return new AdjustedStock(productId, quantity.apply(change), reserved.release(change));
	}

	/** Makes the units of a change that was reserved before available again: they never left the stock. */
	AdjustedStock release(QuantityChange change) {
		return new AdjustedStock(productId, quantity, reserved.release(change));
	}

	/**
	 * Undoes a change already made to the units in stock: those that left enter again, and those that entered leave.
	 * The reserved ones stay the same.
	 *
	 * @throws InsufficientStockException if more units entered than the available ones
	 * @throws StockQuantityLimitExceededException if more units left than the stock can hold again
	 */
	AdjustedStock revert(QuantityChange change) {
		return adjust(change.reversed());
	}

	private void validateAvailable(QuantityChange change) {
		if (!available().covers(change)) {
			throw new InsufficientStockException(productId, available(), change);
		}
	}

	@Override
	public boolean equals(Object other) {
		return other instanceof AdjustedStock that && productId.equals(that.productId);
	}

	@Override
	public int hashCode() {
		return productId.hashCode();
	}

}
