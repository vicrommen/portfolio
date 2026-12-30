package com.vromero.portfolio.inventory_service.utils.assertions.adjustment.api.rest.adjust;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.inventory_service.adjustment.infrastructure.api.rest.adjust.RepeatedProductException;

/**
 * Reusable assertions for {@link RepeatedProductException}.
 */
public final class RepeatedProductExceptionAssertions {

	private RepeatedProductExceptionAssertions() {
	}

	/** The conversion is rejected as a bad request, naming the list and the repeated product. */
	public static void assertRejectedAsRepeated(UUID productId, ThrowingCallable conversion) {
		assertThatThrownBy(conversion).isInstanceOfSatisfying(RepeatedProductException.class, exception -> {
			assertThat(exception.status().value()).isEqualTo(400);
			assertThat(exception.code()).isEqualTo("request.repeated-product");
			assertThat(exception.field()).isEqualTo("adjustments");
		}).hasMessage("adjustments must not repeat a product, but repeated " + productId);
	}

}
