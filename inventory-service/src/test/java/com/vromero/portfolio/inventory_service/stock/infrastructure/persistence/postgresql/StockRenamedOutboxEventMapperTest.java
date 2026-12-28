package com.vromero.portfolio.inventory_service.stock.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.inventory_service.utils.assertions.stock.outbox.StockOutboxEventAssertions.assertRenamed;

import java.time.Clock;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.event.StockEvent;
import com.vromero.portfolio.inventory_service.stock.domain.event.StockRenamed;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.ProductNameMother;
import com.vromero.portfolio.inventory_service.utils.mothers.stock.StockMother;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

import tools.jackson.databind.json.JsonMapper;

class StockRenamedOutboxEventMapperTest {

	private final Clock clock = InstantMother.fixedClock();

	private final StockRenamedOutboxEventMapper mapper =
			new StockRenamedOutboxEventMapper(JsonMapper.builder().build());

	@Test
	void translatesEveryPartOfTheRenamedStock() {
		// Given a renamed stock
		Result<Stock, StockEvent> renamed = StockMother.random().rename(ProductNameMother.withValue("Backpack"), clock);

		// When its event is translated
		OutboxEventEntity event = mapper.toOutboxEvent((StockRenamed) renamed.event().orElseThrow());

		// Then it is a stock.renamed.v1 event of the stock, with its product and its new name
		assertRenamed(renamed.value(), event);
	}

}
