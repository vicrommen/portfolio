package com.vromero.portfolio.inventory_service.adjustment.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.outbox.AdjustmentOutboxEventAssertions.assertConfirmed;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.inventory_service.adjustment.domain.AdjustedStock;
import com.vromero.portfolio.inventory_service.adjustment.domain.Adjustment;
import com.vromero.portfolio.inventory_service.adjustment.domain.event.AdjustmentEvent;
import com.vromero.portfolio.inventory_service.adjustment.domain.event.AdjustmentConfirmed;
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.AdjustedStockMother;
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.AdjustmentMother;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

import tools.jackson.databind.json.JsonMapper;

class AdjustmentConfirmedOutboxEventMapperTest {

	private final AdjustmentConfirmedOutboxEventMapper mapper =
			new AdjustmentConfirmedOutboxEventMapper(JsonMapper.builder().build());

	@Test
	void translatesTheAdjustmentWithTheChangeOfItsProduct() {
		// Given a pending adjustment of 2 units that is confirmed
		AdjustedStock stock = AdjustedStockMother.withUnits(10, 3);
		Result<Adjustment, AdjustmentEvent> confirmed = AdjustmentMother.pendingExitOf(2, stock)
				.confirm(InstantMother.fixedClock());

		// When its event is translated
		OutboxEventEntity event = mapper.toOutboxEvent((AdjustmentConfirmed) confirmed.event().orElseThrow());

		// Then it is an adjustment.confirmed.v1 event of the adjustment, with the units that left
		assertConfirmed(confirmed.value(), stock.productId(), -2, event);
	}

}
