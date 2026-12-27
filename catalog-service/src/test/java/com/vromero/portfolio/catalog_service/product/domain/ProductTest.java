package com.vromero.portfolio.catalog_service.product.domain;

import static com.vromero.portfolio.catalog_service.utils.assertions.product.ProductAssertions.assertAnotherProduct;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.ProductAssertions.assertCreated;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.ProductAssertions.assertCreatedEvent;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.ProductAssertions.assertDiscontinued;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.ProductAssertions.assertDiscontinuedEvent;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.ProductAssertions.assertEnabled;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.ProductAssertions.assertEnabledEvent;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.ProductAssertions.assertHasData;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.ProductAssertions.assertHasNoVersion;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.ProductAssertions.assertHasStatus;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.ProductAssertions.assertRejectedAsMissing;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.ProductAssertions.assertRejectedAsUpdatedBeforeCreated;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.ProductAssertions.assertSameProduct;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.ProductAssertions.assertUnchanged;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.ProductAssertions.assertUpdated;
import static com.vromero.portfolio.catalog_service.utils.assertions.product.ProductAssertions.assertUpdatedEvent;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.catalog_service.product.domain.detail.Description;
import com.vromero.portfolio.catalog_service.product.domain.detail.ProductName;
import com.vromero.portfolio.catalog_service.product.domain.event.ProductEvent;
import com.vromero.portfolio.catalog_service.product.domain.price.Price;
import com.vromero.portfolio.catalog_service.product.domain.status.ProductStatus;
import com.vromero.portfolio.catalog_service.product.domain.timestamp.UpdatedAt;
import com.vromero.portfolio.catalog_service.utils.mothers.product.DescriptionMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.PriceMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductIdMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductNameMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.UpdatedAtMother;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Version;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.MoneyMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.VersionMother;

class ProductTest {

	private final Clock clock = InstantMother.fixedClock();

	@Test
	void createMakesAnAvailableProduct() {
		// Given the data of a product
		ProductName name = ProductNameMother.random();
		Description description = DescriptionMother.random();
		Price price = PriceMother.random();

		// When it is created
		Product product = Product.create(name, description, price, clock).value();

		// Then it has that data and is available, created and updated now
		assertCreated(name, description, price, InstantMother.now(), product);
	}

	@Test
	void createEmitsProductCreatedWithTheProductData() {
		// When a product is created
		Result<Product, ProductEvent> result = Product.create(ProductNameMother.random(), DescriptionMother.random(),
				PriceMother.random(), clock);

		// Then the change is recorded by a ProductCreated event with the data of the product
		assertCreatedEvent(result);
	}

	@Test
	void createMakesAnotherProductEachTime() {
		// Given a product created from some data
		Product product = Product.create(ProductNameMother.random(), DescriptionMother.random(), PriceMother.random(),
				clock).value();

		// When a product is created again from the same data
		Product again = Product.create(product.name(), product.description(), product.price(), clock).value();

		// Then they are different products
		assertAnotherProduct(product, again);
	}

	@Test
	void createRejectsMissingName() {
		// When a product is created without name
		// Then it is rejected
		assertRejectedAsMissing("name",
				() -> Product.create(null, DescriptionMother.random(), PriceMother.random(), clock));
	}

	@Test
	void createRejectsMissingDescription() {
		// When a product is created without description
		// Then it is rejected
		assertRejectedAsMissing("description",
				() -> Product.create(ProductNameMother.random(), null, PriceMother.random(), clock));
	}

	@Test
	void createRejectsMissingPrice() {
		// When a product is created without price
		// Then it is rejected
		assertRejectedAsMissing("price",
				() -> Product.create(ProductNameMother.random(), DescriptionMother.random(), null, clock));
	}

	@Test
	void updateChangesAllTheData() {
		// Given a product, other data for it, and the version a client read before it was changed again
		Product product = ProductMother.random();
		ProductName name = ProductNameMother.other();
		Description description = DescriptionMother.other();
		Price price = PriceMother.other();
		Version expectedVersion = VersionMother.outdated();

		// When the client updates it with that data
		Result<Product, ProductEvent> result = product.update(expectedVersion, Optional.of(name),
				Optional.of(description), Optional.of(price.amount()), Optional.of(price.currency()), clock);

		// Then it has the new data, updated now, with the version the client read, and keeps everything else
		assertUpdated(product, expectedVersion, name, description, price, InstantMother.now(), result);
	}

	@Test
	void updateChangesOnlyTheName() {
		// Given a product and another name
		Product product = ProductMother.random();
		ProductName name = ProductNameMother.other();

		// When it is updated with only that name
		Result<Product, ProductEvent> result = product.update(product.version(), Optional.of(name),
				Optional.empty(), Optional.empty(), Optional.empty(), clock);

		// Then only the name changes, and the rest of its data is kept
		assertUpdated(product, product.version(), name, product.description(), product.price(), InstantMother.now(),
				result);
	}

	@Test
	void updateChangesOnlyTheDescription() {
		// Given a product and another description
		Product product = ProductMother.random();
		Description description = DescriptionMother.other();

		// When it is updated with only that description
		Result<Product, ProductEvent> result = product.update(product.version(), Optional.empty(),
				Optional.of(description), Optional.empty(), Optional.empty(), clock);

		// Then only the description changes, and the rest of its data is kept
		assertUpdated(product, product.version(), product.name(), description, product.price(), InstantMother.now(),
				result);
	}

	@Test
	void updateChangesOnlyTheAmountOfThePrice() {
		// Given a product and another amount
		Product product = ProductMother.random();
		BigDecimal amount = PriceMother.other().amount();

		// When it is updated with only that amount
		Result<Product, ProductEvent> result = product.update(product.version(), Optional.empty(),
				Optional.empty(), Optional.of(amount), Optional.empty(), clock);

		// Then the price has the new amount in the same currency, and the rest of its data is kept
		assertUpdated(product, product.version(), product.name(), product.description(),
				Price.of(amount, product.price().currency()), InstantMother.now(), result);
	}

	@Test
	void updateChangesOnlyTheCurrencyOfThePrice() {
		// Given a product and another currency
		Product product = ProductMother.withPrice(ProductMother.random(), PriceMother.of("50.00", MoneyMother.euro()));

		// When it is updated with only that currency
		Result<Product, ProductEvent> result = product.update(product.version(), Optional.empty(),
				Optional.empty(), Optional.empty(), Optional.of(MoneyMother.yen()), clock);

		// Then the price has the same amount in the new currency, and the rest of its data is kept
		assertUpdated(product, product.version(), product.name(), product.description(),
				PriceMother.of("50", MoneyMother.yen()), InstantMother.now(), result);
	}

	@Test
	void updateKeepsADiscontinuedProductDiscontinued() {
		// Given a discontinued product
		Product product = ProductMother.discontinued();

		// When it is updated
		Product updated = product.update(product.version(), Optional.of(ProductNameMother.other()),
				Optional.of(DescriptionMother.other()), Optional.of(PriceMother.other().amount()),
				Optional.of(PriceMother.other().currency()), clock).value();

		// Then it is still discontinued
		assertHasStatus(ProductStatus.DISCONTINUED, updated);
	}

	@Test
	void updateEmitsProductUpdatedWithEveryPartThatChanged() {
		// Given a product
		Product product = ProductMother.random();
		ProductName name = ProductNameMother.other();
		Description description = DescriptionMother.other();
		Price price = PriceMother.other();

		// When all its data is updated
		Result<Product, ProductEvent> result = product.update(product.version(), Optional.of(name),
				Optional.of(description), Optional.of(price.amount()), Optional.of(price.currency()), clock);

		// Then the change is recorded by a ProductUpdated event with all the new data
		assertUpdatedEvent(Optional.of(name), Optional.of(description), Optional.of(price), result);
	}

	@Test
	void updateEmitsProductUpdatedWithoutThePartsThatDidNotChange() {
		// Given a product
		Product product = ProductMother.random();
		ProductName name = ProductNameMother.other();

		// When it is updated with another name, the description it already has and no price
		Result<Product, ProductEvent> result = product.update(product.version(), Optional.of(name),
				Optional.of(product.description()), Optional.empty(), Optional.empty(), clock);

		// Then the event carries only the new name
		assertUpdatedEvent(Optional.of(name), Optional.empty(), Optional.empty(), result);
	}

	@Test
	void updateEmitsProductUpdatedWithTheWholePriceWhenOnlyItsAmountChanges() {
		// Given a product and another amount
		Product product = ProductMother.random();
		BigDecimal amount = PriceMother.other().amount();

		// When only the amount of its price is updated
		Result<Product, ProductEvent> result = product.update(product.version(), Optional.empty(),
				Optional.empty(), Optional.of(amount), Optional.empty(), clock);

		// Then the event carries the new amount with its currency
		assertUpdatedEvent(Optional.empty(), Optional.empty(),
				Optional.of(Price.of(amount, product.price().currency())), result);
	}

	@Test
	void updateDoesNotModifyTheOriginalProduct() {
		// Given a product
		Product product = ProductMother.random();

		// When it is updated
		product.update(product.version(), Optional.of(ProductNameMother.other()),
				Optional.of(DescriptionMother.other()), Optional.of(PriceMother.other().amount()),
				Optional.of(PriceMother.other().currency()), clock);

		// Then the original keeps its data
		assertHasData(ProductNameMother.random(), DescriptionMother.random(), PriceMother.random(), product);
	}

	@Test
	void updateWithTheSameDataChangesNothing() {
		// Given a product
		Product product = ProductMother.random();

		// When it is updated with the data it already has, even based on an outdated read
		Result<Product, ProductEvent> result = product.update(VersionMother.outdated(),
				Optional.of(product.name()), Optional.of(product.description()),
				Optional.of(product.price().amount()), Optional.of(product.price().currency()), clock);

		// Then it is the same product, with its current version, and nothing is emitted
		assertUnchanged(product, result);
	}

	@Test
	void updateWithoutDataChangesNothing() {
		// Given a product
		Product product = ProductMother.random();

		// When it is updated without any data, even based on an outdated read
		Result<Product, ProductEvent> result = product.update(VersionMother.outdated(), Optional.empty(),
				Optional.empty(), Optional.empty(), Optional.empty(), clock);

		// Then it is the same product, with its current version, and nothing is emitted
		assertUnchanged(product, result);
	}

	@Test
	void updateRejectsMissingVersion() {
		// Given a product
		Product product = ProductMother.random();

		// When it is updated without version
		// Then it is rejected
		assertRejectedAsMissing("version",
				() -> product.update(null, Optional.of(ProductNameMother.other()), Optional.empty(), Optional.empty(),
						Optional.empty(), clock));
	}

	@Test
	void discontinueWithdrawsTheProduct() {
		// Given an available product, and the version a client read before it was changed again
		Product product = ProductMother.random();
		Version expectedVersion = VersionMother.outdated();

		// When the client discontinues it
		Result<Product, ProductEvent> result = product.discontinue(expectedVersion, clock);

		// Then it is discontinued now, with the version the client read, and keeps everything else
		assertDiscontinued(product, expectedVersion, InstantMother.now(), result);
	}

	@Test
	void discontinueEmitsProductDiscontinued() {
		// Given an available product
		Product product = ProductMother.random();

		// When it is discontinued
		Result<Product, ProductEvent> result = product.discontinue(product.version(), clock);

		// Then the change is recorded by a ProductDiscontinued event
		assertDiscontinuedEvent(result);
	}

	@Test
	void discontinueDoesNotModifyTheOriginalProduct() {
		// Given an available product
		Product product = ProductMother.random();

		// When it is discontinued
		product.discontinue(product.version(), clock);

		// Then the original is still available
		assertHasStatus(ProductStatus.AVAILABLE, product);
	}

	@Test
	void discontinueAgainChangesNothing() {
		// Given a discontinued product
		Product product = ProductMother.discontinued();

		// When it is discontinued again, even based on an outdated read
		Result<Product, ProductEvent> result = product.discontinue(VersionMother.outdated(), clock);

		// Then it is the same product, with its current version, and nothing is emitted
		assertUnchanged(product, result);
	}

	@Test
	void discontinueRejectsMissingVersion() {
		// Given a product
		Product product = ProductMother.random();

		// When it is discontinued without the version the client read
		// Then it is rejected
		assertRejectedAsMissing("version", () -> product.discontinue(null, clock));
	}

	@Test
	void enableMakesTheProductAvailableAgain() {
		// Given a discontinued product, and the version a client read before it was changed again
		Product product = ProductMother.discontinued();
		Version expectedVersion = VersionMother.outdated();

		// When the client enables it
		Result<Product, ProductEvent> result = product.enable(expectedVersion, clock);

		// Then it is available now, with the version the client read, and keeps everything else
		assertEnabled(product, expectedVersion, InstantMother.now(), result);
	}

	@Test
	void enableEmitsProductEnabled() {
		// Given a discontinued product
		Product product = ProductMother.discontinued();

		// When it is enabled
		Result<Product, ProductEvent> result = product.enable(product.version(), clock);

		// Then the change is recorded by a ProductEnabled event
		assertEnabledEvent(result);
	}

	@Test
	void enableDoesNotModifyTheOriginalProduct() {
		// Given a discontinued product
		Product product = ProductMother.discontinued();

		// When it is enabled
		product.enable(product.version(), clock);

		// Then the original is still discontinued
		assertHasStatus(ProductStatus.DISCONTINUED, product);
	}

	@Test
	void enableAgainChangesNothing() {
		// Given an available product
		Product product = ProductMother.random();

		// When it is enabled again, even based on an outdated read
		Result<Product, ProductEvent> result = product.enable(VersionMother.outdated(), clock);

		// Then it is the same product, with its current version, and nothing is emitted
		assertUnchanged(product, result);
	}

	@Test
	void enableRejectsMissingVersion() {
		// Given a product
		Product product = ProductMother.discontinued();

		// When it is enabled without the version the client read
		// Then it is rejected
		assertRejectedAsMissing("version", () -> product.enable(null, clock));
	}

	@Test
	void isTheSameProductWhenIdsAreEqualWhateverItsState() {
		// Given a product
		Product product = ProductMother.random();

		// When another one has the same id but another status
		Product otherState = ProductMother.withStatus(product, ProductStatus.DISCONTINUED);

		// Then both are the same product
		assertSameProduct(product, otherState);
	}

	@Test
	void isAnotherProductWhenIdsDiffer() {
		// Given a product
		Product product = ProductMother.random();

		// When another one has the same state but a different id
		Product otherId = ProductMother.withId(product, ProductIdMother.random());

		// Then they are different products
		assertAnotherProduct(product, otherId);
	}

	@Test
	void acceptsProductWithoutVersion() {
		// When a product that has never been stored is rebuilt without version
		Product product = ProductMother.withVersion(ProductMother.random(), null);

		// Then it has none
		assertHasNoVersion(product);
	}

	@Test
	void rejectsMissingId() {
		// When a product is rebuilt without id
		// Then it is rejected
		assertRejectedAsMissing("id", () -> ProductMother.withId(ProductMother.random(), null));
	}

	@Test
	void rejectsMissingName() {
		// When a product is rebuilt without name
		// Then it is rejected
		assertRejectedAsMissing("name", () -> ProductMother.withName(ProductMother.random(), null));
	}

	@Test
	void rejectsMissingDescription() {
		// When a product is rebuilt without description
		// Then it is rejected
		assertRejectedAsMissing("description", () -> ProductMother.withDescription(ProductMother.random(), null));
	}

	@Test
	void rejectsMissingPrice() {
		// When a product is rebuilt without price
		// Then it is rejected
		assertRejectedAsMissing("price", () -> ProductMother.withPrice(ProductMother.random(), null));
	}

	@Test
	void rejectsMissingStatus() {
		// When a product is rebuilt without status
		// Then it is rejected
		assertRejectedAsMissing("status", () -> ProductMother.withStatus(ProductMother.random(), null));
	}

	@Test
	void rejectsMissingCreatedAt() {
		// When a product is rebuilt without creation moment
		// Then it is rejected
		assertRejectedAsMissing("createdAt", () -> ProductMother.withCreatedAt(ProductMother.random(), null));
	}

	@Test
	void rejectsMissingUpdatedAt() {
		// When a product is rebuilt without update moment
		// Then it is rejected
		assertRejectedAsMissing("updatedAt", () -> ProductMother.withUpdatedAt(ProductMother.random(), null));
	}

	@Test
	void rejectsUpdateBeforeCreation() {
		// Given a product and a moment before its creation
		Product product = ProductMother.random();
		UpdatedAt before = UpdatedAtMother.at(product.createdAt().value().minusSeconds(1));

		// When the product is rebuilt as updated at that moment
		// Then it is rejected
		assertRejectedAsUpdatedBeforeCreated(before, product.createdAt(),
				() -> ProductMother.withUpdatedAt(product, before));
	}

}
