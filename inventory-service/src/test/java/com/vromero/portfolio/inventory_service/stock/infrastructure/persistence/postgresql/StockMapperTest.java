package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.inventory_service.utils.assertions.stock.QuantityAssertions.assertRejectedAsNegative;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.ReservedQuantityAssertions.assertRejectedAsAboveQuantity;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.StockAssertions.assertSameState;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.UpdatedAtMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.VersionMother;

class StockMapperTest {

	@Test
	void rebuildsAStockWithEveryPart() {
		// Given a stored stock, with reserved units and updated after its creation
		Stock stock = StockMother.withUpdatedAt(StockMother.withUnits(StockMother.random(), 10, 3),
				UpdatedAtMother.at(InstantMother.now()));

		// When it is mapped to an entity and back
		Stock rebuilt = StockMapper.toDomain(StockMapper.toEntity(stock));

		// Then every part is kept
		assertSameState(stock, rebuilt);
	}

	@Test
	void keepsTheMissingVersionOfANewStock() {
		// Given a stock that has never been stored, so it has no version
		Stock stock = StockMother.withVersion(StockMother.random(), null);

		// When it is mapped to an entity and back
		StockEntity entity = StockMapper.toEntity(stock);
		Stock rebuilt = StockMapper.toDomain(entity);

		// Then the entity has no version, so it is inserted as a new one, and neither has the stock
		assertThat(entity.getVersion()).isNull();
		assertSameState(stock, rebuilt);
	}

	@Test
	void keepsAStoredVersion() {
		// Given a stock that has been stored
		Stock stock = StockMother.withVersion(StockMother.random(), VersionMother.stored());

		// When it is mapped to an entity
		StockEntity entity = StockMapper.toEntity(stock);

		// Then the entity has the same version
		assertThat(entity.getVersion()).isEqualTo(VersionMother.storedValue());
	}

	@Test
	void rejectsAStoredQuantityBelowZero() {
		// Given a stored stock with a negative quantity
		StockEntity stored = StockMapper.toEntity(StockMother.random());
		int quantity = QuantityMother.negativeValue();
		StockEntity entity = new StockEntity(stored.getId(), stored.getProductName(), quantity,
				stored.getReserved(), stored.getCreatedAt(), stored.getUpdatedAt(), stored.getVersion());

		// When it is rebuilt
		// Then it is rejected because of the quantity
		assertRejectedAsNegative(quantity, () -> StockMapper.toDomain(entity));
	}

	@Test
	void rejectsMoreStoredUnitsReservedThanInStock() {
		// Given a stored stock of 3 units with 4 reserved
		StockEntity stored = StockMapper.toEntity(StockMother.random());
		StockEntity entity = new StockEntity(stored.getId(), stored.getProductName(), 3, 4, stored.getCreatedAt(),
				stored.getUpdatedAt(), stored.getVersion());

		// When it is rebuilt
		// Then it is rejected because of the reserved units
		assertRejectedAsAboveQuantity(4, 3, () -> StockMapper.toDomain(entity));
	}

}
