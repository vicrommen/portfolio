package com.vromero.portfolio.catalog_service.utils.assertions.product.api.rest;

import static org.assertj.core.api.Assertions.assertThat;

import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.infrastructure.api.rest.ProductResponse;
import com.vromero.portfolio.shared_kernel.utils.assertions.api.rest.MoneyResponseAssertions;

/**
 * Reusable assertions for {@link ProductResponse}.
 */
public final class ProductResponseAssertions {

	private ProductResponseAssertions() {
	}

	/** The response represents the product: the value of every part and the name of its status. */
	public static void assertRepresents(Product expected, ProductResponse actual) {
		assertThat(actual).isNotNull();
		assertThat(actual.id()).isEqualTo(expected.id().value());
		assertThat(actual.name()).isEqualTo(expected.name().value());
		assertThat(actual.description()).isEqualTo(expected.description().value());
		MoneyResponseAssertions.assertRepresents(expected.price(), actual.price());
		assertThat(actual.status()).isEqualTo(expected.status().name());
		assertThat(actual.createdAt()).isEqualTo(expected.createdAt().value());
		assertThat(actual.updatedAt()).isEqualTo(expected.updatedAt().value());
	}

	/** The responses are of different products. */
	public static void assertNotSameProduct(ProductResponse unexpected, ProductResponse actual) {
		assertThat(actual).isNotNull();
		assertThat(actual.id()).isNotEqualTo(unexpected.id());
	}

}
