package com.vromero.portfolio.order_service.utils.assertions.order.catalog.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.util.List;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.order_service.order.application.place.CatalogProduct;
import com.vromero.portfolio.order_service.order.application.place.CatalogProducts;
import com.vromero.portfolio.order_service.order.infrastructure.catalog.rest.AvailableProductsResponse;
import com.vromero.portfolio.shared_kernel.domain.InvalidValueException;

/**
 * Reusable assertions for {@link AvailableProductsResponse}.
 */
public final class AvailableProductsResponseAssertions {

	private AvailableProductsResponseAssertions() {
	}

	/** The products converted are the expected ones, with every part equal, in the same order. */
	public static void assertConvertedInto(List<CatalogProduct> expected, CatalogProducts actual) {
		assertThat(actual.value()).containsExactlyElementsOf(expected);
	}

	/**
	 * The product is rejected as an unexpected error, which keeps the rejection of the domain as its cause,
	 * and not as an invalid value, which the API would answer as an error of the client.
	 */
	public static void assertRejectedAsUnexpected(ThrowingCallable conversion) {
		assertThatIllegalStateException().isThrownBy(conversion)
				.withMessageStartingWith("catalog-service answered an invalid product: ")
				.withCauseInstanceOf(InvalidValueException.class);
	}

}
