package com.vromero.portfolio.inventory_service.utils.mothers.stock;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.product.ProductName;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.Quantity;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.ReservedQuantity;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.CreatedAt;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.UpdatedAt;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Version;
import com.vromero.portfolio.shared_kernel.utils.mothers.VersionMother;

/**
 * Creates {@link Stock} instances for tests, rebuilt through the canonical constructor from the
 * mothers of its parts. Each {@code withX} method returns the given stock with a single part
 * changed, for scenarios about that part.
 */
public final class StockMother {

	private StockMother() {
	}

	/** A stored stock with some units, none of them reserved, created and updated at the same moment. */
	public static Stock random() {
		return new Stock(ProductIdMother.random(), ProductNameMother.random(), QuantityMother.random(),
				ReservedQuantityMother.none(), CreatedAtMother.random(), UpdatedAtMother.random(),
				VersionMother.stored());
	}

	/** A stock without reserved units, with the given values of the fields that searches filter and sort by. */
	public static Stock withSearchFields(ProductId id, ProductName productName, Quantity quantity,
			CreatedAt createdAt, UpdatedAt updatedAt) {
		return new Stock(id, productName, quantity, ReservedQuantityMother.none(), createdAt, updatedAt,
				random().version());
	}

	public static Stock withId(Stock stock, ProductId id) {
		return new Stock(id, stock.productName(), stock.quantity(), stock.reserved(), stock.createdAt(),
				stock.updatedAt(), stock.version());
	}

	public static Stock withProductName(Stock stock, ProductName productName) {
		return new Stock(stock.id(), productName, stock.quantity(), stock.reserved(), stock.createdAt(),
				stock.updatedAt(), stock.version());
	}

	public static Stock withQuantity(Stock stock, Quantity quantity) {
		return new Stock(stock.id(), stock.productName(), quantity, stock.reserved(), stock.createdAt(),
				stock.updatedAt(), stock.version());
	}

	/** The given stock with the given units, some of them reserved. */
	public static Stock withUnits(Stock stock, int quantity, int reserved) {
		return new Stock(stock.id(), stock.productName(), QuantityMother.of(quantity), ReservedQuantityMother.of(reserved),
				stock.createdAt(), stock.updatedAt(), stock.version());
	}

	public static Stock withReserved(Stock stock, ReservedQuantity reserved) {
		return new Stock(stock.id(), stock.productName(), stock.quantity(), reserved, stock.createdAt(),
				stock.updatedAt(), stock.version());
	}

	public static Stock withCreatedAt(Stock stock, CreatedAt createdAt) {
		return new Stock(stock.id(), stock.productName(), stock.quantity(), stock.reserved(), createdAt,
				stock.updatedAt(), stock.version());
	}

	public static Stock withUpdatedAt(Stock stock, UpdatedAt updatedAt) {
		return new Stock(stock.id(), stock.productName(), stock.quantity(), stock.reserved(), stock.createdAt(),
				updatedAt, stock.version());
	}

	public static Stock withVersion(Stock stock, Version version) {
		return new Stock(stock.id(), stock.productName(), stock.quantity(), stock.reserved(), stock.createdAt(),
				stock.updatedAt(), version);
	}

}
