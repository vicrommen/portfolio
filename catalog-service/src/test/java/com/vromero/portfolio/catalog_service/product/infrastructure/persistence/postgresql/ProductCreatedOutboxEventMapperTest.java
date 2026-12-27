package com.vromero.portfolio.catalog_service.product.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.catalog_service.utils.assertions.product.outbox.ProductOutboxEventAssertions.assertCreated;

import java.time.Clock;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.domain.event.ProductCreated;
import com.vromero.portfolio.catalog_service.product.domain.event.ProductEvent;
import com.vromero.portfolio.catalog_service.utils.mothers.product.DescriptionMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.PriceMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductNameMother;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

import tools.jackson.databind.json.JsonMapper;

class ProductCreatedOutboxEventMapperTest {

	private final Clock clock = InstantMother.fixedClock();

	private final ProductCreatedOutboxEventMapper mapper = new ProductCreatedOutboxEventMapper(
			JsonMapper.builder().build());

	@Test
	void translatesEveryPartOfTheCreatedProduct() {
		// Given a created product
		Result<Product, ProductEvent> created = Product.create(ProductNameMother.random(), DescriptionMother.random(),
				PriceMother.random(), clock);

		// When its event is translated
		OutboxEventEntity event = mapper.toOutboxEvent((ProductCreated) created.event().orElseThrow());

		// Then it is a product.created.v1 event of the product, with its name, description and price
		assertCreated(created.value(), event);
	}

}
