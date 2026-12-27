 package com.vromero.portfolio.catalog_service.product.domain;

import static com.vromero.portfolio.shared_kernel.domain.Validations.requireNonNull;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.Currency;
import java.util.Objects;
import java.util.Optional;

import com.vromero.portfolio.catalog_service.product.domain.detail.Description;
import com.vromero.portfolio.catalog_service.product.domain.detail.ProductName;
import com.vromero.portfolio.catalog_service.product.domain.event.ProductCreated;
import com.vromero.portfolio.catalog_service.product.domain.event.ProductDiscontinued;
import com.vromero.portfolio.catalog_service.product.domain.event.ProductEnabled;
import com.vromero.portfolio.catalog_service.product.domain.event.ProductEvent;
import com.vromero.portfolio.catalog_service.product.domain.event.ProductUpdated;
import com.vromero.portfolio.catalog_service.product.domain.price.Price;
import com.vromero.portfolio.catalog_service.product.domain.status.ProductStatus;
import com.vromero.portfolio.catalog_service.product.domain.timestamp.CreatedAt;
import com.vromero.portfolio.catalog_service.product.domain.timestamp.UpdatedAt;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Aggregate;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Version;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * Product of the catalog: the root of the product aggregate.
 * <p>
 * Immutable: every change returns a new instance. New products are created with {@link #create}; the
 * canonical constructor only rebuilds an existing product (for example, from persistence). Both
 * validate it, so an invalid product cannot exist.
 * <p>
 * Invariants:
 * <ul>
 * <li>Every part is mandatory except the version.</li>
 * <li>The last update is not before the creation, as validated by {@link UpdatedAt}.</li>
 * <li>The version is {@code null} until the product is stored. The product carries it without
 * comparing or incrementing it: new products have none, the operations requested by a client on the
 * product it read ({@link #update}, {@link #discontinue} and {@link #enable}) set the version the client
 * read, and the persistence adapters set the stored one (ADR-0036).</li>
 * </ul>
 * Products are equal by identity: two instances with the same id are the same product, whatever their
 * state.
 */
@RecordBuilder
public record Product(ProductId id, ProductName name, Description description, Price price, ProductStatus status,
		CreatedAt createdAt, UpdatedAt updatedAt, Version version)
		implements Aggregate<ProductId>, ProductBuilder.With {

	private static final String ID = "id";
	private static final String NAME = "name";
	private static final String DESCRIPTION = "description";
	private static final String PRICE = "price";
	private static final String STATUS = "status";
	private static final String CREATED_AT = "createdAt";
	private static final String UPDATED_AT = "updatedAt";
	private static final String VERSION = "version";

	public Product {
		requireNonNull(ValueUtils.of(ID, id));
		requireNonNull(ValueUtils.of(NAME, name));
		requireNonNull(ValueUtils.of(DESCRIPTION, description));
		requireNonNull(ValueUtils.of(PRICE, price));
		requireNonNull(ValueUtils.of(STATUS, status));
		requireNonNull(ValueUtils.of(CREATED_AT, createdAt));
		requireNonNull(ValueUtils.of(UPDATED_AT, updatedAt));
		updatedAt.validateNotBefore(createdAt);
	}

	/**
	 * Creates a new product: available, without a version and with a newly generated id. It is created
	 * and updated at the current moment of the clock, read once so that both moments are the same. Emits
	 * {@link ProductCreated}.
	 * <p>
	 * Unlike the other operations, it is not idempotent: every call generates a new product.
	 */
	public static Result<Product, ProductEvent> create(ProductName name, Description description, Price price,
			Clock clock) {
		Objects.requireNonNull(clock, "clock must not be null");
		CreatedAt createdAt = CreatedAt.now(clock);
		UpdatedAt updatedAt = UpdatedAt.of(createdAt.value(), clock);
		Product product = new Product(ProductId.generate(), name, description, price, ProductStatus.AVAILABLE,
				createdAt, updatedAt, null);
		return Result.changed(product, ProductCreated.of(product));
	}

	/**
	 * Changes the name, the description and the price of the product, whatever its status, and updates it
	 * at the current moment of the clock. Emits {@link ProductUpdated}, with the three as they are after
	 * the change.
	 * <p>
	 * Each of them is optional, and so are the amount and the currency of the price, which can change on
	 * their own ({@link Price#with}): an empty one keeps its current value. None can be removed, since
	 * every product has them all.
	 * <p>
	 * The product is updated by a client on the product it read: the changed product carries the version
	 * the client read ({@code expectedVersion}), not the one it was loaded with, so that persistence
	 * stores it only if nobody changed it since the client read it (ADR-0036).
	 * <p>
	 * Idempotent: if the product already has the given data, or none is given, it is returned unchanged,
	 * with its current version and without an event.
	 */
	public Result<Product, ProductEvent> update(Version expectedVersion, Optional<ProductName> newName,
			Optional<Description> newDescription, Optional<BigDecimal> newPriceAmount,
			Optional<Currency> newPriceCurrency, Clock clock) {
		requireNonNull(ValueUtils.of(VERSION, expectedVersion));
		Objects.requireNonNull(clock, "clock must not be null");
		ProductName updatedName = newName.orElse(name);
		Description updatedDescription = newDescription.orElse(description);
		Price updatedPrice = price.with(newPriceAmount, newPriceCurrency);
		if (name.equals(updatedName) && description.equals(updatedDescription) && price.equals(updatedPrice)) {
			return Result.unchanged(this);
		}
		Product updated = with(product -> product.version(expectedVersion)
				.name(updatedName)
				.description(updatedDescription)
				.price(updatedPrice)
				.updatedAt(UpdatedAt.now(clock)));
		return Result.changed(updated, ProductUpdated.of(updated));
	}

	/**
	 * Withdraws the product from the catalog and updates it at the current moment of the clock. Emits
	 * {@link ProductDiscontinued}.
	 * <p>
	 * The product is discontinued by a client on the product it read: the changed product carries the
	 * version the client read ({@code expectedVersion}), not the one it was loaded with, so that
	 * persistence stores it only if nobody changed it since the client read it (ADR-0036).
	 * <p>
	 * Idempotent: if the product is already discontinued, it is returned unchanged, with its current
	 * version and without an event.
	 */
	public Result<Product, ProductEvent> discontinue(Version expectedVersion, Clock clock) {
		requireNonNull(ValueUtils.of(VERSION, expectedVersion));
		Objects.requireNonNull(clock, "clock must not be null");
		if (status == ProductStatus.DISCONTINUED) {
			return Result.unchanged(this);
		}
		Product discontinued = with(product -> product.version(expectedVersion)
				.status(ProductStatus.DISCONTINUED)
				.updatedAt(UpdatedAt.now(clock)));
		return Result.changed(discontinued, ProductDiscontinued.of(discontinued));
	}

	/**
	 * Makes a discontinued product available again and updates it at the current moment of the clock.
	 * Emits {@link ProductEnabled}.
	 * <p>
	 * As in {@link #discontinue}, the changed product carries the version the client read
	 * ({@code expectedVersion}).
	 * <p>
	 * Idempotent: if the product is already available, it is returned unchanged, with its current version
	 * and without an event.
	 */
	public Result<Product, ProductEvent> enable(Version expectedVersion, Clock clock) {
		requireNonNull(ValueUtils.of(VERSION, expectedVersion));
		Objects.requireNonNull(clock, "clock must not be null");
		if (status == ProductStatus.AVAILABLE) {
			return Result.unchanged(this);
		}
		Product enabled = with(product -> product.version(expectedVersion)
				.status(ProductStatus.AVAILABLE)
				.updatedAt(UpdatedAt.now(clock)));
		return Result.changed(enabled, ProductEnabled.of(enabled));
	}

	@Override
	public boolean equals(Object other) {
		return this == other || (other instanceof Product product && id.equals(product.id));
	}

	@Override
	public int hashCode() {
		return id.hashCode();
	}

}
