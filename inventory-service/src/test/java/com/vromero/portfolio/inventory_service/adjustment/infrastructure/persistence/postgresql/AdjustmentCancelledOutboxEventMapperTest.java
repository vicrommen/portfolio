package com.vromero.portfolio.inventory_service.adjustment.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.outbox.AdjustmentOutboxEventAssertions.assertCancelled;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustedStock;
import com.vromero.portfolio.inventory_service.adjustment.domain.Adjustment;
import com.vromero.portfolio.inventory_service.adjustment.domain.event.AdjustmentEvent;
import com.vromero.portfolio.inventory_service.adjustment.domain.event.AdjustmentCancelled;
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.AdjustedStockMother;
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.AdjustmentMother;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

import tools.jackson.databind.json.JsonMapper;

class AdjustmentCancelledOutboxEventMapperTest {

	private final AdjustmentCancelledOutboxEventMapper mapper =
			new AdjustmentCancelledOutboxEventMapper(JsonMapper.builder().build());

	@Test
	void translatesTheAdjustmentWithTheChangeOfItsProduct() {
		// Given a pending adjustment of 2 units that is cancelled
		AdjustedStock stock = AdjustedStockMother.withUnits(10, 3);
		Result<Adjustment, AdjustmentEvent> cancelled = AdjustmentMother.pendingExitOf(2, stock)
				.cancel(InstantMother.fixedClock());

		// When its event is translated
		OutboxEventEntity event = mapper.toOutboxEvent((AdjustmentCancelled) cancelled.event().orElseThrow());

		// Then it is an adjustment.cancelled.v1 event of the adjustment, with the units that would have left
		assertCancelled(cancelled.value(), stock.productId(), -2, event);
	}

}
