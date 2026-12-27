package com.vromero.portfolio.catalog_service.product.infrastructure.api.rest.update;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.catalog_service.utils.mothers.product.api.rest.update.UpdateProductRequestMother;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.MoneyRequest;

class UpdateProductRequestTest {

	@Test
	void givesEveryPartThatWasSent() {
		// Given a request with every member
		UpdateProductRequest request = UpdateProductRequestMother.other();

		// When its parts are read
		// Then each one is the one sent
		assertThat(request.newName()).contains(request.name());
		assertThat(request.newDescription()).contains(request.description());
		assertThat(request.newPriceAmount()).contains(request.price().amount());
		assertThat(request.newPriceCurrency()).contains(request.price().currency());
	}

	@Test
	void hasEveryPartEmptyWhenNothingWasSent() {
		// Given a request without members
		// When its parts are read
		// Then they are all empty
		assertEveryPartIsEmpty(UpdateProductRequestMother.empty());
	}

	@Test
	void hasNoPriceWhenItWasSentWithoutParts() {
		// Given a request with a price that has neither amount nor currency
		// When its parts are read
		// Then they are all empty
		assertEveryPartIsEmpty(new UpdateProductRequest(null, null, new MoneyRequest(null, null)));
	}

	private static void assertEveryPartIsEmpty(UpdateProductRequest request) {
		assertThat(request.newName()).isEmpty();
		assertThat(request.newDescription()).isEmpty();
		assertThat(request.newPriceAmount()).isEmpty();
		assertThat(request.newPriceCurrency()).isEmpty();
	}

}
