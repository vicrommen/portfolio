package com.vromero.portfolio.inventory_service.adjustment.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.AdjustmentAssertions.assertStoredAs;
import static com.vromero.portfolio.inventory_service.utils.assertions.stock.QuantityChangeAssertions.assertRejectedAsZero;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.vromero.portfolio.inventory_service.adjustment.domain.Adjustment;
import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustmentStatus;
import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql.StockEntity;
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.AdjustmentIdMother;
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.AdjustmentMother;
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.StockChangesMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityChangeMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.VersionMother;

class AdjustmentMapperTest {

	@ParameterizedTest
	@EnumSource(AdjustmentStatus.class)
	void rebuildsAStoredAdjustmentWithEveryPart(AdjustmentStatus status) {
		// Given a stored adjustment in a status
		Adjustment adjustment = AdjustmentMother.withStatus(AdjustmentMother.random(), status);

		// When it is mapped to an entity and back
		Adjustment rebuilt = AdjustmentMapper.toDomain(toEntity(adjustment));

		// Then every part is kept, also its version
		assertStoredAs(adjustment, VersionMother.storedValue(), rebuilt);
	}

	@Test
	void hasNoVersionWhenItHasNeverBeenStored() {
		// Given a new adjustment
		Stock stock = StockMother.withUnits(StockMother.random(), 10, 3);
		Adjustment adjustment = Adjustment.adjust(AdjustmentIdMother.random(),
				StockChangesMother.exitOf(stock, 2), List.of(stock),
				InstantMother.fixedClock()).value();

		// When it is mapped to an entity
		AdjustmentEntity entity = toEntity(adjustment);

		// Then the entity has none, so it is inserted
		assertThat(entity.getVersion()).isNull();
	}

	@Test
	void rejectsAStoredChangeOfZeroUnits() {
		// Given a stored adjustment with a change of zero units
		AdjustmentEntity entity = toEntity(AdjustmentMother.random());
		entity.addChange(rowOf(StockMother.random().id(), 10, 0), QuantityChangeMother.zero());

		// When it is rebuilt
		// Then it is rejected because of the change
		assertRejectedAsZero(() -> AdjustmentMapper.toDomain(entity));
	}

	/** The entity of the adjustment, joined to rows with the units of its stocks. */
	private static AdjustmentEntity toEntity(Adjustment adjustment) {
		return AdjustmentMapper.toEntity(adjustment, productId -> adjustment.stocks().stream()
				.filter(stock -> stock.productId().equals(productId))
				.map(stock -> rowOf(productId, stock.quantity().value(), stock.reserved().value()))
				.findFirst().orElseThrow());
	}

	private static StockEntity rowOf(ProductId productId, int quantity, int reserved) {
		return new StockEntity(productId.value(), "Keyboard", quantity, reserved, InstantMother.past(),
				InstantMother.past(), 0L);
	}

}
