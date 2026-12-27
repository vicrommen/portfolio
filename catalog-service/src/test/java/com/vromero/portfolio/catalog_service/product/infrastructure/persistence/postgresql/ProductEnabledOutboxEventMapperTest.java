package com.vromero.portfolio.catalog_service.product.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.catalog_service.utils.assertions.product.outbox.ProductOutboxEventAssertions.assertEnabled;

import java.time.Clock;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.domain.event.ProductEnabled;
import com.vromero.portfolio.catalog_service.product.domain.event.ProductEvent;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductMother;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

import tools.jackson.databind.json.JsonMapper;

class ProductEnabledOutboxEventMapperTest {

	private final Clock clock = InstantMother.fixedClock();

	private final ProductEnabledOutboxEventMapper mapper = new ProductEnabledOutboxEventMapper(
			JsonMapper.builder().build());

	@Test
	void translatesTheEnabledProduct() {
		// Given a product made available again
		Product product = ProductMother.discontinued();
		Result<Product, ProductEvent> enabled = product.enable(product.version(), clock);

		// When its event is translated
		OutboxEventEntity event = mapper.toOutboxEvent((ProductEnabled) enabled.event().orElseThrow());

		// Then it is a product.enabled.v1 event of the product, with its id
		assertEnabled(enabled.value(), event);
	}

}
