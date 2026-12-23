package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.inventory_service.utils.assertions.stock.outbox.StockOutboxEventAssertions.assertAdjusted;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.event.StockAdjusted;
import com.vromero.portfolio.inventory_service.stock.domain.event.StockEvent;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovement;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityChangeMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMovementMother;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;

import tools.jackson.databind.json.JsonMapper;

class StockAdjustedOutboxEventMapperTest {

	private final StockAdjustedOutboxEventMapper mapper =
			new StockAdjustedOutboxEventMapper(JsonMapper.builder().build());

	@Test
	void translatesTheAdjustedStockWithItsMovement() {
		// Given a stock of 3 units that 2 of them leave
		Stock stock = StockMother.withQuantity(StockMother.random(), QuantityMother.of(3));
		StockMovement movement = StockMovementMother.of(stock, QuantityChangeMother.exitOf(2));
		Result<Stock, StockEvent> adjusted = stock.adjust(movement);

		// When its event is translated
		OutboxEventEntity event = mapper.toOutboxEvent((StockAdjusted) adjusted.event().orElseThrow());

		// Then it is a stock.adjusted.v1 event of the stock, with the movement and the units after it
		assertAdjusted(adjusted.value(), movement, event);
	}

}
