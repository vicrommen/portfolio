package com.vromero.portfolio.catalog_service.product.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.catalog_service.utils.assertions.product.outbox.ProductOutboxEventAssertions.assertDiscontinued;

import java.time.Clock;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.domain.event.ProductDiscontinued;
import com.vromero.portfolio.catalog_service.product.domain.event.ProductEvent;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductMother;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

import tools.jackson.databind.json.JsonMapper;

class ProductDiscontinuedOutboxEventMapperTest {

	private final Clock clock = InstantMother.fixedClock();

	private final ProductDiscontinuedOutboxEventMapper mapper = new ProductDiscontinuedOutboxEventMapper(
			JsonMapper.builder().build());

	@Test
	void translatesTheDiscontinuedProduct() {
		// Given a discontinued product
		Product product = ProductMother.random();
		Result<Product, ProductEvent> discontinued = product.discontinue(product.version(), clock);

		// When its event is translated
		OutboxEventEntity event = mapper.toOutboxEvent((ProductDiscontinued) discontinued.event().orElseThrow());

		// Then it is a product.discontinued.v1 event of the product, with its id
		assertDiscontinued(discontinued.value(), event);
	}

}
