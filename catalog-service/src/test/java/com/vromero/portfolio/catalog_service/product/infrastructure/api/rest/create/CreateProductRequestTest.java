package com.vromero.portfolio.catalog_service.product.infrastructure.api.rest.create;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.catalog_service.utils.mothers.product.api.rest.create.CreateProductRequestMother;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.MoneyRequest;

class CreateProductRequestTest {

	@Test
	void keepsThePriceItWasSent() {
		// Given a request with a price
		CreateProductRequest request = CreateProductRequestMother.random();

		// When its price is read
		// Then it is the one sent
		assertThat(request.priceOrEmpty()).isEqualTo(request.price());
	}

	@Test
	void hasAPriceWithEveryPartMissingWhenItWasNotSent() {
		// Given a request without a price
		CreateProductRequest request = CreateProductRequestMother.withoutPrice(CreateProductRequestMother.random());

		// When its price is read
		// Then every part is missing, for the domain to reject
		assertThat(request.priceOrEmpty()).isEqualTo(new MoneyRequest(null, null));
	}

}
