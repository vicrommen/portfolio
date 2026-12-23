package com.vromero.portfolio.inventory_service.utils.assertions.stock;

import java.util.UUID;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.inventory_service.stock.domain.ProductId;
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

	public static void assertCreatedFrom(UUID expectedValue, ProductId actual) {
		IdAssertions.assertCreatedFrom(expectedValue, actual);
	}

	public static void assertRejectedAsNotVersion4(UUID value, ThrowingCallable creation) {
		IdAssertions.assertRejectedAsNotVersion4("productId", value, creation);
	}

}
