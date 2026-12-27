package com.vromero.portfolio.catalog_service.utils.assertions.product;

import java.util.UUID;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.catalog_service.product.domain.ProductId;
import com.vromero.portfolio.shared_kernel.utils.assertions.IdAssertions;

/**
 * Reusable assertions for {@link ProductId}. The generic identifier checks and rejection messages
 * come from the shared {@link IdAssertions}.
 */
public final class ProductIdAssertions {

	private ProductIdAssertions() {
	}

	public static void assertEquals(ProductId expected, ProductId actual) {
		IdAssertions.assertEquals(expected, actual);
	}

	public static void assertNotEquals(ProductId unexpected, ProductId actual) {
		IdAssertions.assertNotEquals(unexpected, actual);
	}

	public static void assertCreatedFrom(UUID expectedValue, ProductId actual) {
		IdAssertions.assertCreatedFrom(expectedValue, actual);
	}

	public static void assertIsVersion4(ProductId actual) {
		IdAssertions.assertIsVersion4(actual);
	}

	public static void assertRejectedAsNotVersion4(UUID value, ThrowingCallable creation) {
		IdAssertions.assertRejectedAsNotVersion4("productId", value, creation);
	}

}
