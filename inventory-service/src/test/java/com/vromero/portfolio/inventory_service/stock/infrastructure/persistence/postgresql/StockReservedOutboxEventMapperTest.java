package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.inventory_service.utils.assertions.stock.outbox.StockOutboxEventAssertions.assertReserved;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.event.StockReserved;
import com.vromero.portfolio.inventory_service.stock.domain.event.StockEvent;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovement;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMovementMother;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;

import tools.jackson.databind.json.JsonMapper;

class StockReservedOutboxEventMapperTest {

	private final StockReservedOutboxEventMapper mapper =
			new StockReservedOutboxEventMapper(JsonMapper.builder().build());

	@Test
	void translatesTheReservedUnitsWithTheirMovement() {
		// Given a stock of 10 units, 3 of them reserved, where 2 more are reserved
		Stock stock = StockMother.withUnits(StockMother.random(), 10, 3);
		StockMovement movement = StockMovementMother.pendingExitOf(stock, 2);
		Result<Stock, StockEvent> reserved = stock.reserve(movement);

		// When its event is translated
		OutboxEventEntity event = mapper.toOutboxEvent((StockReserved) reserved.event().orElseThrow());

		// Then it is a stock.reserved.v1 event of the stock, with the movement and the units reserved after it
		assertReserved(reserved.value(), movement, event);
	}

}
