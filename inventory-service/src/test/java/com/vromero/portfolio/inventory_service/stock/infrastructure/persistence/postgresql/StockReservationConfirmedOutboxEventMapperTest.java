package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.inventory_service.utils.assertions.stock.outbox.StockOutboxEventAssertions.assertReservationConfirmed;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.event.StockReservationConfirmed;
import com.vromero.portfolio.inventory_service.stock.domain.event.StockEvent;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovement;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMovementMother;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

import tools.jackson.databind.json.JsonMapper;

class StockReservationConfirmedOutboxEventMapperTest {

	private final StockReservationConfirmedOutboxEventMapper mapper =
			new StockReservationConfirmedOutboxEventMapper(JsonMapper.builder().build());

	@Test
	void translatesTheConfirmedReservationWithItsMovement() {
		// Given a stock of 10 units, 3 of them reserved, where a movement of 2 of them is confirmed
		Stock stock = StockMother.withUnits(StockMother.random(), 10, 3);
		StockMovement movement = StockMovementMother.pendingExitOf(stock, 2);
		Result<Stock, StockEvent> confirmed = stock.confirm(movement, InstantMother.fixedClock());

		// When its event is translated
		OutboxEventEntity event = mapper.toOutboxEvent((StockReservationConfirmed) confirmed.event().orElseThrow());

		// Then it is a stock.reservation-confirmed.v1 event of the stock, with the movement and the units after it
		assertReservationConfirmed(confirmed.value(), movement, event);
	}

}
