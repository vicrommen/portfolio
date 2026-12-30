package com.vromero.portfolio.inventory_service.adjustment.infrastructure.api.rest;

import static com.vromero.portfolio.inventory_service.utils.assertions.adjustment.api.rest.AdjustmentResponseAssertions.assertRepresents;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.inventory_service.adjustment.domain.Adjustment;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.AdjustmentIdMother;
import com.vromero.portfolio.inventory_service.utils.mothers.adjustment.AdjustmentMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.QuantityChangeMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

class AdjustmentResponseAssemblerTest {

	@Test
	void representsTheAdjustmentWithTheChangeOfEveryProduct() {
		// Given an adjustment where units enter a stock and leave another one
		Stock first = StockMother.withUnits(StockMother.random(), 10, 3);
		Stock second = StockMother.withUnits(StockMother.random(), 5, 0);
		Adjustment adjustment = Adjustment.adjust(AdjustmentIdMother.random(),
				AdjustmentMother.changesOf(first, QuantityChangeMother.entryOf(5), second,
						QuantityChangeMother.exitOf(2)),
				List.of(first, second), InstantMother.fixedClock()).value();

		// When its response is built
		AdjustmentResponse response = AdjustmentResponseAssembler.toResponse(adjustment);

		// Then it represents the adjustment
		assertRepresents(adjustment, response);
	}

}
