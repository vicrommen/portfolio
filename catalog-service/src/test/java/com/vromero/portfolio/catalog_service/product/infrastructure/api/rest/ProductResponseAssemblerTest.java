package com.vromero.portfolio.catalog_service.product.infrastructure.api.rest;

import static com.vromero.portfolio.catalog_service.utils.assertions.product.api.rest.ProductResponseAssertions.assertRepresents;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.domain.status.ProductStatus;
import com.vromero.portfolio.catalog_service.utils.mothers.product.ProductMother;
import com.vromero.portfolio.catalog_service.utils.mothers.product.UpdatedAtMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

class ProductResponseAssemblerTest {

	@ParameterizedTest
	@EnumSource(ProductStatus.class)
	void representsEveryPartOfTheProductInEveryStatus(ProductStatus status) {
		// Given a product in the status, updated after it was created
		Product updated = ProductMother.withUpdatedAt(ProductMother.random(), UpdatedAtMother.at(InstantMother.now()));
		Product product = ProductMother.withStatus(updated, status);

		// When its response is built
		ProductResponse response = ProductResponseAssembler.toResponse(product);

		// Then it represents the product
		assertRepresents(product, response);
	}

}
