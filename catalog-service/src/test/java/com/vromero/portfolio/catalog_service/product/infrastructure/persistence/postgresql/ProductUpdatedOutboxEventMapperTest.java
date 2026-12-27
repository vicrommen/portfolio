package com.vromero.portfolio.catalog_service.product.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.catalog_service.utils.assertions.product.outbox.ProductOutboxEventAssertions.assertUpdated;

import java.time.Clock;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.domain.event.ProductUpdated;
import com.vromero.portfolio.catalog_service.product.domain.event.ProductEvent;
import com.vromero.portfolio.catalog_service.utils.mothers.product.DescriptionMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.PriceMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductNameMother;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

import tools.jackson.databind.json.JsonMapper;

class ProductUpdatedOutboxEventMapperTest {

	private final Clock clock = InstantMother.fixedClock();

	private final ProductUpdatedOutboxEventMapper mapper = new ProductUpdatedOutboxEventMapper(
			JsonMapper.builder().build());

	@Test
	void translatesTheNewDataOfTheProduct() {
		// Given an updated product
		Product product = ProductMother.random();
		Result<Product, ProductEvent> updated = product.update(product.version(),
				Optional.of(ProductNameMother.other()), Optional.of(DescriptionMother.other()),
				Optional.of(PriceMother.other().amount()), Optional.of(PriceMother.other().currency()), clock);

		// When its event is translated
		OutboxEventEntity event = mapper.toOutboxEvent((ProductUpdated) updated.event().orElseThrow());

		// Then it is a product.updated.v1 event of the product, with its new name, description and price
		assertUpdated(product, updated.value(), event);
	}

	@Test
	void translatesThePartsThatDidNotChangeAsNull() {
		// Given a product of which only the price was updated
		Product product = ProductMother.random();
		Result<Product, ProductEvent> updated = product.update(product.version(), Optional.empty(),
				Optional.empty(), Optional.of(PriceMother.other().amount()), Optional.empty(), clock);

		// When its event is translated
		OutboxEventEntity event = mapper.toOutboxEvent((ProductUpdated) updated.event().orElseThrow());

		// Then it carries the new price, and null for the name and the description
		assertUpdated(product, updated.value(), event);
	}

}
