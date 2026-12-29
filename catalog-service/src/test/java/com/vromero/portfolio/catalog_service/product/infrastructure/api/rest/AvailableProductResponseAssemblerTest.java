package com.vromero.portfolio.catalog_service.product.infrastructure.api.rest;

import static com.vromero.portfolio.catalog_service.utils.assertions.product.api.rest.AvailableProductResponseAssertions.assertRepresents;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductMother;

class AvailableProductResponseAssemblerTest {

	@Test
	void representsEveryPartOfTheProductThatABuyerReads() {
		// Given an available product
		Product product = ProductMother.random();

		// When its response is built
		AvailableProductResponse response = AvailableProductResponseAssembler.toResponse(product);

		// Then it represents the product
		assertRepresents(product, response);
	}

}
