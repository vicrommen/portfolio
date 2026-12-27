package com.vromero.portfolio.catalog_service.utils.assertions.product;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.Optional;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.catalog_service.product.domain.Product;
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
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Version;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValidationsAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions;

/**
 * Reusable assertions for {@link Product}.
 */
public final class ProductAssertions {

	private ProductAssertions() {
	}

	/**
	 * The product is a newly created one: with the given data and an id, available, without a version,
	 * created and updated at the given moment.
	 */
	public static void assertCreated(ProductName name, Description description, Price price, Instant now,
			Product actual) {
		assertThat(actual.id()).isNotNull();
		assertThat(actual.name()).isEqualTo(name);
		assertThat(actual.description()).isEqualTo(description);
		assertThat(actual.price()).isEqualTo(price);
		assertThat(actual.status()).isEqualTo(ProductStatus.AVAILABLE);
		assertThat(actual.createdAt().value()).isEqualTo(now);
		assertThat(actual.updatedAt().value()).isEqualTo(now);
		assertThat(actual.version()).isNull();
	}

	/**
	 * The product is a newly created one as stored: available, at its first version, with the given data,
	 * and created and updated at the same moment.
	 */
	public static void assertStoredAsCreated(ProductName name, Description description, Price price,
			Product actual) {
		assertThat(actual.name()).isEqualTo(name);
		assertThat(actual.description()).isEqualTo(description);
		assertThat(actual.price()).isEqualTo(price);
		assertThat(actual.status()).isEqualTo(ProductStatus.AVAILABLE);
		assertThat(actual.updatedAt().value()).isEqualTo(actual.createdAt().value());
		assertThat(actual.version().value()).isZero();
	}

	/** The result is a change whose event records that the product was created, with its data. */
	public static void assertCreatedEvent(Result<Product, ProductEvent> actual) {
		Product product = actual.value();
		assertThat(actual.changed()).isTrue();
		assertThat(actual.event()).containsInstanceOf(ProductCreated.class);
		ProductCreated event = (ProductCreated) actual.event().orElseThrow();
		assertThat(event.productId()).isEqualTo(product.id());
		assertThat(event.name()).isEqualTo(product.name());
		assertThat(event.description()).isEqualTo(product.description());
		assertThat(event.price()).isEqualTo(product.price());
		assertThat(event.occurredAt()).isEqualTo(product.updatedAt().value());
	}

	/**
	 * The result holds the product with the given data, updated at the given moment, with the version the
	 * client read and every other part as in the original product.
	 */
	public static void assertUpdated(Product original, Version expectedVersion, ProductName name,
			Description description, Price price, Instant now, Result<Product, ProductEvent> actual) {
		Product updated = actual.value();
		assertThat(actual.changed()).isTrue();
		assertThat(updated.name()).isEqualTo(name);
		assertThat(updated.description()).isEqualTo(description);
		assertThat(updated.price()).isEqualTo(price);
		assertThat(updated.updatedAt().value()).isEqualTo(now);
		assertThat(updated.version()).isEqualTo(expectedVersion);
		assertThat(updated.id()).isEqualTo(original.id());
		assertThat(updated.status()).isEqualTo(original.status());
		assertThat(updated.createdAt()).isEqualTo(original.createdAt());
	}

	/**
	 * The product is the original one as stored once updated: with the given data, at its next version,
	 * updated later, and with every other part as in the original product.
	 */
	public static void assertStoredAsUpdated(Product original, ProductName name, Description description,
			Price price, Product actual) {
		assertThat(actual.name()).isEqualTo(name);
		assertThat(actual.description()).isEqualTo(description);
		assertThat(actual.price()).isEqualTo(price);
		assertThat(actual.version().value()).isEqualTo(original.version().value() + 1);
		assertThat(actual.updatedAt().value()).isAfter(original.updatedAt().value());
		assertThat(actual.id()).isEqualTo(original.id());
		assertThat(actual.status()).isEqualTo(original.status());
		assertThat(actual.createdAt()).isEqualTo(original.createdAt());
	}

	/**
	 * The result is a change whose event records that the product was updated, with the given parts, empty
	 * for those that did not change.
	 */
	public static void assertUpdatedEvent(Optional<ProductName> name, Optional<Description> description,
			Optional<Price> price, Result<Product, ProductEvent> actual) {
		Product product = actual.value();
		assertThat(actual.changed()).isTrue();
		assertThat(actual.event()).containsInstanceOf(ProductUpdated.class);
		ProductUpdated event = (ProductUpdated) actual.event().orElseThrow();
		assertThat(event.productId()).isEqualTo(product.id());
		assertThat(event.name()).isEqualTo(name);
		assertThat(event.description()).isEqualTo(description);
		assertThat(event.price()).isEqualTo(price);
		assertThat(event.occurredAt()).isEqualTo(product.updatedAt().value());
	}

	public static void assertHasData(ProductName name, Description description, Price price, Product actual) {
		assertThat(actual.name()).isEqualTo(name);
		assertThat(actual.description()).isEqualTo(description);
		assertThat(actual.price()).isEqualTo(price);
	}

	/**
	 * The result holds the product discontinued, updated at the given moment, with the version the
	 * client read and every other part as in the original product.
	 */
	public static void assertDiscontinued(Product original, Version expectedVersion, Instant now,
			Result<Product, ProductEvent> actual) {
		Product discontinued = actual.value();
		assertThat(actual.changed()).isTrue();
		assertThat(discontinued.status()).isEqualTo(ProductStatus.DISCONTINUED);
		assertThat(discontinued.updatedAt().value()).isEqualTo(now);
		assertThat(discontinued.version()).isEqualTo(expectedVersion);
		assertThat(discontinued.id()).isEqualTo(original.id());
		assertThat(discontinued.name()).isEqualTo(original.name());
		assertThat(discontinued.description()).isEqualTo(original.description());
		assertThat(discontinued.price()).isEqualTo(original.price());
		assertThat(discontinued.createdAt()).isEqualTo(original.createdAt());
	}

	/**
	 * The product is the original one as stored once discontinued: at its next version, updated later, and
	 * with every other part as in the original product.
	 */
	public static void assertStoredAsDiscontinued(Product original, Product actual) {
		assertThat(actual.status()).isEqualTo(ProductStatus.DISCONTINUED);
		assertThat(actual.version().value()).isEqualTo(original.version().value() + 1);
		assertThat(actual.updatedAt().value()).isAfter(original.updatedAt().value());
		assertThat(actual.id()).isEqualTo(original.id());
		assertThat(actual.name()).isEqualTo(original.name());
		assertThat(actual.description()).isEqualTo(original.description());
		assertThat(actual.price()).isEqualTo(original.price());
		assertThat(actual.createdAt()).isEqualTo(original.createdAt());
	}

	/** The result is a change whose event records that the product was discontinued. */
	public static void assertDiscontinuedEvent(Result<Product, ProductEvent> actual) {
		Product product = actual.value();
		assertThat(actual.changed()).isTrue();
		assertThat(actual.event()).containsInstanceOf(ProductDiscontinued.class);
		ProductDiscontinued event = (ProductDiscontinued) actual.event().orElseThrow();
		assertThat(event.productId()).isEqualTo(product.id());
		assertThat(event.occurredAt()).isEqualTo(product.updatedAt().value());
	}

	/**
	 * The result holds the product available again, updated at the given moment, with the version the
	 * client read and every other part as in the original product.
	 */
	public static void assertEnabled(Product original, Version expectedVersion, Instant now,
			Result<Product, ProductEvent> actual) {
		Product enabled = actual.value();
		assertThat(actual.changed()).isTrue();
		assertThat(enabled.status()).isEqualTo(ProductStatus.AVAILABLE);
		assertThat(enabled.updatedAt().value()).isEqualTo(now);
		assertThat(enabled.version()).isEqualTo(expectedVersion);
		assertThat(enabled.id()).isEqualTo(original.id());
		assertThat(enabled.name()).isEqualTo(original.name());
		assertThat(enabled.description()).isEqualTo(original.description());
		assertThat(enabled.price()).isEqualTo(original.price());
		assertThat(enabled.createdAt()).isEqualTo(original.createdAt());
	}

	/**
	 * The product is the original one as stored once enabled: available, at its next version, updated
	 * later, and with every other part as in the original product.
	 */
	public static void assertStoredAsEnabled(Product original, Product actual) {
		assertThat(actual.status()).isEqualTo(ProductStatus.AVAILABLE);
		assertThat(actual.version().value()).isEqualTo(original.version().value() + 1);
		assertThat(actual.updatedAt().value()).isAfter(original.updatedAt().value());
		assertThat(actual.id()).isEqualTo(original.id());
		assertThat(actual.name()).isEqualTo(original.name());
		assertThat(actual.description()).isEqualTo(original.description());
		assertThat(actual.price()).isEqualTo(original.price());
		assertThat(actual.createdAt()).isEqualTo(original.createdAt());
	}

	/** The result is a change whose event records that the product was enabled. */
	public static void assertEnabledEvent(Result<Product, ProductEvent> actual) {
		Product product = actual.value();
		assertThat(actual.changed()).isTrue();
		assertThat(actual.event()).containsInstanceOf(ProductEnabled.class);
		ProductEnabled event = (ProductEnabled) actual.event().orElseThrow();
		assertThat(event.productId()).isEqualTo(product.id());
		assertThat(event.occurredAt()).isEqualTo(product.updatedAt().value());
	}

	/** The operation changed nothing: the result is the same instance, without an event. */
	public static void assertUnchanged(Product original, Result<Product, ProductEvent> actual) {
		assertThat(actual.changed()).isFalse();
		assertThat(actual.value()).isSameAs(original);
		assertThat(actual.event()).isEmpty();
	}

	public static void assertHasStatus(ProductStatus expected, Product actual) {
		assertThat(actual.status()).isEqualTo(expected);
	}

	public static void assertHasNoVersion(Product actual) {
		assertThat(actual.version()).isNull();
	}

	/** Both are the same product: products are equal by identity, whatever their state. */
	public static void assertSameProduct(Product expected, Product actual) {
		ValueObjectAssertions.assertEquals(expected, actual);
	}

	public static void assertAnotherProduct(Product unexpected, Product actual) {
		ValueObjectAssertions.assertNotEquals(unexpected, actual);
	}

	/**
	 * Both products have every part equal, including the version. Products are equal by id, so
	 * {@link #assertSameProduct} does not compare their state; this does, for example, to check that a
	 * product is rebuilt from persistence as it was stored.
	 */
	public static void assertSameState(Product expected, Product actual) {
		assertThat(actual.id()).isEqualTo(expected.id());
		assertThat(actual.name()).isEqualTo(expected.name());
		assertThat(actual.description()).isEqualTo(expected.description());
		assertThat(actual.price()).isEqualTo(expected.price());
		assertThat(actual.status()).isEqualTo(expected.status());
		assertThat(actual.createdAt()).isEqualTo(expected.createdAt());
		assertThat(actual.updatedAt()).isEqualTo(expected.updatedAt());
		assertThat(actual.version()).isEqualTo(expected.version());
	}

	public static void assertRejectedAsMissing(String part, ThrowingCallable creation) {
		ValidationsAssertions.assertRejectedAsNull(part, creation);
	}

	public static void assertRejectedAsUpdatedBeforeCreated(UpdatedAt updatedAt, CreatedAt createdAt,
			ThrowingCallable creation) {
		UpdatedAtAssertions.assertRejectedAsBeforeCreation(updatedAt, createdAt, creation);
	}

}
