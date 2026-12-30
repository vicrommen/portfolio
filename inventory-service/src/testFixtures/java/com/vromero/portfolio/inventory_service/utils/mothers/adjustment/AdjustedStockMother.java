package com.vromero.portfolio.inventory_service.utils.mothers.adjustment;

import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustedStock;
import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.Quantity;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.ReservedQuantity;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.ProductIdMother;

/**
 * Creates {@link AdjustedStock} instances for tests.
 */
public final class AdjustedStockMother {

	private AdjustedStockMother() {
	}

	/** The stock of a random product with those units, some of them reserved. */
	public static AdjustedStock withUnits(int quantity, int reserved) {
		return new AdjustedStock(ProductIdMother.random(), Quantity.of(quantity), ReservedQuantity.of(reserved));
	}

	public static AdjustedStock withProductId(AdjustedStock stock, ProductId productId) {
		return new AdjustedStock(productId, stock.quantity(), stock.reserved());
	}

	public static AdjustedStock withQuantity(AdjustedStock stock, Quantity quantity) {
		return new AdjustedStock(stock.productId(), quantity, stock.reserved());
	}

	public static AdjustedStock withReserved(AdjustedStock stock, ReservedQuantity reserved) {
		return new AdjustedStock(stock.productId(), stock.quantity(), reserved);
	}

}
