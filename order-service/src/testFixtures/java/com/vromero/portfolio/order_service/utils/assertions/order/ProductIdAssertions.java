package com.vromero.portfolio.order_service.utils.assertions.order;

import java.util.UUID;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.order_service.order.domain.line.ProductId;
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

	public static void assertRejectedAsNull(ThrowingCallable creation) {
		IdAssertions.assertRejectedAsNull("productId", creation);
	}

	public static void assertRejectedAsNotVersion4(UUID value, ThrowingCallable creation) {
		IdAssertions.assertRejectedAsNotVersion4("productId", value, creation);
	}

}
