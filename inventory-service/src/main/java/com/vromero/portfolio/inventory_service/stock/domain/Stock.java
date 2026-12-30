package com.vromero.portfolio.inventory_service.stock.domain;

import static com.vromero.portfolio.shared_kernel.domain.Validations.requireNonNull;

import java.time.Clock;
import java.util.Objects;

import com.vromero.portfolio.inventory_service.stock.domain.event.StockEvent;
import com.vromero.portfolio.inventory_service.stock.domain.event.StockRegistered;
import com.vromero.portfolio.inventory_service.stock.domain.event.StockRenamed;
import com.vromero.portfolio.inventory_service.stock.domain.product.ProductName;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.AvailableQuantity;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.Quantity;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.ReservedQuantity;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.CreatedAt;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.UpdatedAt;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Aggregate;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Version;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * Units of a product in stock: the root of the stock aggregate.
 * <p>
 * There is one stock per product, so it is identified by the id of the product.
 * <p>
 * Immutable: every change returns a new instance. New stocks are registered with {@link #register};
 * the canonical constructor only rebuilds an existing stock (for example, from persistence). Both
 * validate it, so an invalid stock cannot exist.
 * <p>
 * Invariants:
 * <ul>
 * <li>Every part is mandatory except the version.</li>
 * <li>The units reserved are not more than the units in stock, as validated by {@link ReservedQuantity}.</li>
 * <li>The last update is not before the creation, as validated by {@link UpdatedAt}.</li>
 * <li>The version is {@code null} until the stock is stored. The stock carries it without comparing
 * or incrementing it: new stocks have none, every other operation keeps it, and the persistence adapters set
 * the stored one (ADR-0036).</li>
 * </ul>
 * Stocks are equal by identity: two instances with the same id are the same stock, whatever their
 * state.
 */
@RecordBuilder
public record Stock(ProductId id, ProductName productName, Quantity quantity, ReservedQuantity reserved,
		CreatedAt createdAt, UpdatedAt updatedAt, Version version)
		implements Aggregate<ProductId>, StockBuilder.With {

	private static final String PRODUCT_ID = "productId";
	private static final String PRODUCT_NAME = "productName";
	private static final String QUANTITY = "quantity";
	private static final String RESERVED = "reserved";
	private static final String CREATED_AT = "createdAt";
	private static final String UPDATED_AT = "updatedAt";

	public Stock {
		requireNonNull(ValueUtils.of(PRODUCT_ID, id));
		requireNonNull(ValueUtils.of(PRODUCT_NAME, productName));
		requireNonNull(ValueUtils.of(QUANTITY, quantity));
		requireNonNull(ValueUtils.of(RESERVED, reserved));
		requireNonNull(ValueUtils.of(CREATED_AT, createdAt));
		requireNonNull(ValueUtils.of(UPDATED_AT, updatedAt));
		reserved.validateNotAbove(quantity);
		updatedAt.validateNotBefore(createdAt);
	}

	/**
	 * Registers the stock of a product, without units and without a version. It is created and updated
	 * at the current moment of the clock, read once so that both moments are the same. Emits
	 * {@link StockRegistered}.
	 * <p>
	 * It does not know whether the product already has a stock: registering the same product again
	 * returns another instance of the same stock, without units, so the caller has to store it only if
	 * there is none, and call {@link #registerAgain} on the stock that exists.
	 */
	public static Result<Stock, StockEvent> register(ProductId productId, ProductName productName, Clock clock) {
		Objects.requireNonNull(clock, "clock must not be null");
		CreatedAt createdAt = CreatedAt.now(clock);
		UpdatedAt updatedAt = UpdatedAt.of(createdAt.value(), clock);
		Stock stock = new Stock(productId, productName, Quantity.zero(), ReservedQuantity.zero(), createdAt,
				updatedAt, null);
		return Result.changed(stock, StockRegistered.of(stock));
	}

	/**
	 * Answers a repeated registration of the product of this stock, which already exists. With the same
	 * product name it changes nothing, so a registration can be retried: the stock keeps its units.
	 *
	 * @throws StockAlreadyRegisteredException if the product name is another one
	 */
	public Result<Stock, StockEvent> registerAgain(ProductName productName) {
		requireNonNull(ValueUtils.of(PRODUCT_NAME, productName));
		if (!this.productName.equals(productName)) {
			throw new StockAlreadyRegisteredException(id, this.productName, productName);
		}
		return Result.unchanged(this);
	}

	/**
	 * Changes the name of the product of this stock, because the product was renamed, and updates the stock at
	 * the current moment of the clock. Emits {@link StockRenamed}. With the name it already has, it changes
	 * nothing.
	 * <p>
	 * The stock keeps the version it was loaded with, and persistence rejects it if it was changed in between.
	 */
	public Result<Stock, StockEvent> rename(ProductName newProductName, Clock clock) {
		requireNonNull(ValueUtils.of(PRODUCT_NAME, newProductName));
		Objects.requireNonNull(clock, "clock must not be null");
		if (productName.equals(newProductName)) {
			return Result.unchanged(this);
		}
		Stock renamed = with(stock -> stock.productName(newProductName)
				.updatedAt(UpdatedAt.now(clock)));
		return Result.changed(renamed, StockRenamed.of(renamed));
	}

	/** The units that can be taken from the stock: those it has without the reserved ones. */
	public AvailableQuantity available() {
		return AvailableQuantity.of(quantity, reserved);
	}

	@Override
	public boolean equals(Object other) {
		return this == other || (other instanceof Stock stock && id.equals(stock.id));
	}

	@Override
	public int hashCode() {
		return id.hashCode();
	}

}
