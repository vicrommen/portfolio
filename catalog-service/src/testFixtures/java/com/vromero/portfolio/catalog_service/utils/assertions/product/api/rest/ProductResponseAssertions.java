package com.vromero.portfolio.catalog_service.utils.assertions.product.api.rest;

import static org.assertj.core.api.Assertions.assertThat;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.infrastructure.api.rest.ProductResponse;
import com.vromero.portfolio.shared_kernel.domain.criteria.Page;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.PageResponse;
import com.vromero.portfolio.shared_kernel.utils.assertions.api.rest.MoneyResponseAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.api.rest.PageResponseAssertions;

/**
 * Reusable assertions for {@link ProductResponse}.
 */
public final class ProductResponseAssertions {

	private static final ParameterizedTypeReference<PageResponse<ProductResponse>> PAGE_OF_PRODUCTS =
			new ParameterizedTypeReference<>() {
			};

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

	/**
	 * The response answers the page of products: {@code 200 OK}, as JSON, without an {@code ETag}, and
	 * each product represented by the response in the same position, with the same page, size, total of
	 * items and number of pages.
	 */
	public static void assertAnswersPage(Page<Product> expected, ResponseSpec actual) {
		PageResponseAssertions.assertAnswers(expected, actual, PAGE_OF_PRODUCTS,
				ProductResponseAssertions::assertRepresents);
	}

	/** The responses are of different products. */
	public static void assertNotSameProduct(ProductResponse unexpected, ProductResponse actual) {
		assertThat(actual).isNotNull();
		assertThat(actual.id()).isNotEqualTo(unexpected.id());
	}

}
