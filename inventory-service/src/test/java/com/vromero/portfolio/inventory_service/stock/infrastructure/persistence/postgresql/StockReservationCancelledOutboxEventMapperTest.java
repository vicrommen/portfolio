package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.inventory_service.utils.assertions.stock.outbox.StockOutboxEventAssertions.assertReservationCancelled;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.event.StockReservationCancelled;
import com.vromero.portfolio.inventory_service.stock.domain.event.StockEvent;
import com.vromero.portfolio.inventory_service.stock.domain.movement.StockMovement;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMovementMother;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

import tools.jackson.databind.json.JsonMapper;

class StockReservationCancelledOutboxEventMapperTest {

	private final StockReservationCancelledOutboxEventMapper mapper =
			new StockReservationCancelledOutboxEventMapper(JsonMapper.builder().build());

	@Test
	void translatesTheCancelledReservationWithItsMovement() {
		// Given a stock of 10 units, 3 of them reserved, where a movement of 2 of them is cancelled
		Stock stock = StockMother.withUnits(StockMother.random(), 10, 3);
		StockMovement movement = StockMovementMother.pendingExitOf(stock, 2);
		Result<Stock, StockEvent> cancelled = stock.cancel(movement, InstantMother.fixedClock());

		// When its event is translated
		OutboxEventEntity event = mapper.toOutboxEvent((StockReservationCancelled) cancelled.event().orElseThrow());

		// Then it is a stock.reservation-cancelled.v1 event of the stock, with the movement and the units reserved after it
		assertReservationCancelled(cancelled.value(), movement, event);
	}

}
