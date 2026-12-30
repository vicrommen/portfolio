package com.vromero.portfolio.inventory_service.adjustment.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.outbox.AdjustmentOutboxEventAssertions.assertReserved;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.inventory_service.adjustment.domain.Adjustment;
import com.vromero.portfolio.inventory_service.adjustment.domain.event.AdjustmentEvent;
import com.vromero.portfolio.inventory_service.adjustment.domain.event.AdjustmentReserved;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.AdjustmentIdMother;
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.AdjustmentMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityChangeMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMother;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

import tools.jackson.databind.json.JsonMapper;

class AdjustmentReservedOutboxEventMapperTest {

	private final AdjustmentReservedOutboxEventMapper mapper =
			new AdjustmentReservedOutboxEventMapper(JsonMapper.builder().build());

	@Test
	void translatesTheAdjustmentWithTheChangeOfItsProduct() {
		// Given 2 units of a stock that are reserved
		Stock stock = StockMother.withUnits(StockMother.random(), 10, 3);
		Result<Adjustment, AdjustmentEvent> reserved = Adjustment.reserve(AdjustmentIdMother.random(),
				AdjustmentMother.changesOf(stock, QuantityChangeMother.exitOf(2)), List.of(stock),
				InstantMother.fixedClock());

		// When its event is translated
		OutboxEventEntity event = mapper.toOutboxEvent((AdjustmentReserved) reserved.event().orElseThrow());

		// Then it is an adjustment.reserved.v1 event of the adjustment, with the units that would leave
		assertReserved(reserved.value(), stock.id(), -2, event);
	}

}
