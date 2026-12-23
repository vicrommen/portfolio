package com.vromero.portfolio.inventory_service.stock.domain;

import static com.vromero.portfolio.inventory_service.utils.assertions.stock.QuantityAssertions.assertRejectedAsInsufficient;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertAdjusted;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertAdjustedEvent;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertAnotherStock;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertHasQuantity;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertHasNoVersion;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertRegistered;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertRegisteredEvent;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertRejectedAsMissing;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertRejectedAsUpdatedBeforeCreated;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertSameStock;

import java.time.Clock;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.inventory_service.stock.domain.event.StockEvent;
import com.vromero.portfolio.inventory_service.stock.domain.product.ProductName;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.Quantity;
import com.vromero.portfolio.inventory_service.stock.domain.quantity.QuantityChange;
import com.vromero.portfolio.inventory_service.stock.domain.timestamp.UpdatedAt;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.ProductIdMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.ProductNameMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityChangeMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.UpdatedAtMother;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

class StockTest {

	private final Clock clock = InstantMother.fixedClock();

	@Test
	void registerCreatesAStockWithoutUnits() {
		// Given a product
		ProductId productId = ProductIdMother.random();
		ProductName productName = ProductNameMother.random();

		// When its stock is registered
		Stock stock = Stock.register(productId, productName, clock).value();

		// Then it is the stock of that product, without units, created and updated now
		assertRegistered(productId, productName, InstantMother.now(), stock);
	}

	@Test
	void registerEmitsStockRegisteredWithTheStockData() {
		// When a stock is registered
		Result<Stock, StockEvent> result = Stock.register(ProductIdMother.random(), ProductNameMother.random(), clock);

		// Then the change is recorded by a StockRegistered event with the data of the stock
		assertRegisteredEvent(result);
	}

	@Test
	void registerRejectsMissingProductId() {
		// When a stock is registered without product id
		// Then it is rejected
		assertRejectedAsMissing("productId", () -> Stock.register(null, ProductNameMother.random(), clock));
	}

	@Test
	void registerRejectsMissingProductName() {
		// When a stock is registered without product name
		// Then it is rejected
		assertRejectedAsMissing("productName", () -> Stock.register(ProductIdMother.random(), null, clock));
	}

	@Test
	void isTheSameStockWhenIdsAreEqualWhateverItsState() {
		// Given a stock
		Stock stock = StockMother.random();

		// When another one has the same id but a different quantity
		Stock otherState = StockMother.withQuantity(stock, QuantityMother.of(stock.quantity().value() + 1));

		// Then both are the same stock
		assertSameStock(stock, otherState);
	}

	@Test
	void isAnotherStockWhenIdsDiffer() {
		// Given a stock
		Stock stock = StockMother.random();

		// When another one has the same state but a different id
		Stock otherId = StockMother.withId(stock, ProductIdMother.random());

		// Then they are different stocks
		assertAnotherStock(stock, otherId);
	}

	@Test
	void acceptsStockWithoutVersion() {
		// When a stock that has never been stored is created without version
		Stock stock = StockMother.withVersion(StockMother.random(), null);

		// Then it has none
		assertHasNoVersion(stock);
	}

	@Test
	void rejectsMissingId() {
		// When a stock is rebuilt without id
		// Then it is rejected
		assertRejectedAsMissing("productId", () -> StockMother.withId(StockMother.random(), null));
	}

	@Test
	void rejectsMissingProductName() {
		// When a stock is rebuilt without product name
		// Then it is rejected
		assertRejectedAsMissing("productName", () -> StockMother.withProductName(StockMother.random(), null));
	}

	@Test
	void rejectsMissingQuantity() {
		// When a stock is rebuilt without quantity
		// Then it is rejected
		assertRejectedAsMissing("quantity", () -> StockMother.withQuantity(StockMother.random(), null));
	}

	@Test
	void rejectsMissingCreatedAt() {
		// When a stock is rebuilt without creation moment
		// Then it is rejected
		assertRejectedAsMissing("createdAt", () -> StockMother.withCreatedAt(StockMother.random(), null));
	}

	@Test
	void rejectsMissingUpdatedAt() {
		// When a stock is rebuilt without update moment
		// Then it is rejected
		assertRejectedAsMissing("updatedAt", () -> StockMother.withUpdatedAt(StockMother.random(), null));
	}

	@Test
	void rejectsUpdateBeforeCreation() {
		// Given a stock and a moment before its creation
		Stock stock = StockMother.random();
		UpdatedAt before = UpdatedAtMother.at(stock.createdAt().value().minusSeconds(1));

		// When the stock is rebuilt as updated at that moment
		// Then it is rejected
		assertRejectedAsUpdatedBeforeCreated(before, stock.createdAt(),
				() -> StockMother.withUpdatedAt(stock, before));
	}

	@Test
	void adjustAddsTheUnitsThatEnter() {
		// Given a stock of 3 units
		Stock stock = StockMother.withQuantity(StockMother.random(), QuantityMother.of(3));

		// When 5 units enter
		Result<Stock, StockEvent> result = stock.adjust(QuantityChangeMother.entryOf(5), clock);

		// Then it has 8, is updated now and keeps everything else
		assertAdjusted(stock, QuantityMother.of(8), InstantMother.now(), result);
	}

	@Test
	void adjustRemovesTheUnitsThatLeave() {
		// Given a stock of 3 units
		Stock stock = StockMother.withQuantity(StockMother.random(), QuantityMother.of(3));

		// When 2 units leave
		Result<Stock, StockEvent> result = stock.adjust(QuantityChangeMother.exitOf(2), clock);

		// Then it has 1, is updated now and keeps everything else
		assertAdjusted(stock, QuantityMother.of(1), InstantMother.now(), result);
	}

	@Test
	void adjustEmitsStockAdjusted() {
		// Given a stock and a change
		Stock stock = StockMother.random();
		QuantityChange change = QuantityChangeMother.random();

		// When the stock is adjusted
		Result<Stock, StockEvent> result = stock.adjust(change, clock);

		// Then the change is recorded by a StockAdjusted event
		assertAdjustedEvent(change, result);
	}

	@Test
	void adjustDoesNotModifyTheOriginalStock() {
		// Given a stock
		Stock stock = StockMother.random();
		Quantity quantity = stock.quantity();

		// When it is adjusted
		stock.adjust(QuantityChangeMother.random(), clock);

		// Then the original keeps its quantity
		assertHasQuantity(quantity, stock);
	}

	@Test
	void adjustRejectsMoreUnitsLeavingThanTheStockHas() {
		// Given a stock and a change of one unit more than it has
		Stock stock = StockMother.random();
		QuantityChange change = QuantityChangeMother.exitOfMoreThan(stock.quantity());

		// When it is adjusted
		// Then it is rejected as insufficient
		assertRejectedAsInsufficient(stock.quantity(), change, () -> stock.adjust(change, clock));
	}

	@Test
	void adjustRejectsMissingChange() {
		// Given a stock
		Stock stock = StockMother.random();

		// When it is adjusted without a change
		// Then it is rejected
		assertRejectedAsMissing("change", () -> stock.adjust(null, clock));
	}

}
