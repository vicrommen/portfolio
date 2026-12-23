package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.inventory_service.utils.assertions.stock.outbox.StockOutboxEventAssertions.assertRegistered;

import java.time.Clock;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.event.StockEvent;
import com.vromero.portfolio.inventory_service.stock.domain.event.StockRegistered;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.ProductIdMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.ProductNameMother;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

import tools.jackson.databind.json.JsonMapper;

class StockRegisteredOutboxEventMapperTest {

	private final Clock clock = InstantMother.fixedClock();

	private final StockRegisteredOutboxEventMapper mapper =
			new StockRegisteredOutboxEventMapper(JsonMapper.builder().build());

	@Test
	void translatesEveryPartOfTheRegisteredStock() {
		// Given a registered stock
		Result<Stock, StockEvent> registered = Stock.register(ProductIdMother.random(), ProductNameMother.random(),
				clock);

		// When its event is translated
		OutboxEventEntity event = mapper.toOutboxEvent((StockRegistered) registered.event().orElseThrow());

		// Then it is a stock.registered.v1 event of the stock, with its product and its units
		assertRegistered(registered.value(), event);
	}

}
