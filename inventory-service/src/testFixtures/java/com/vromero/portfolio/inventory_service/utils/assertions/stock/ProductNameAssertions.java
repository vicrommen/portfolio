package com.vromero.portfolio.inventory_service.utils.assertions.stock;

import static org.assertj.core.api.Assertions.assertThat;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.inventory_service.stock.domain.product.ProductName;
import com.vromero.portfolio.shared_kernel.domain.text.TextSize;
import com.vromero.portfolio.shared_kernel.utils.assertions.TextAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions;

/**
 * Reusable assertions for {@link ProductName}. Text rules and their messages come from the shared
 * {@link TextAssertions}.
 */
public final class ProductNameAssertions {

	private ProductNameAssertions() {
	}

	public static void assertEquals(ProductName expected, ProductName actual) {
		ValueObjectAssertions.assertEquals(expected, actual);
	}

	public static void assertHasValue(String expectedValue, ProductName actual) {
		assertThat(actual.value()).isEqualTo(expectedValue);
		assertThat(actual.toString()).isEqualTo(expectedValue);
	}

	public static void assertRejectedAsBlank(ThrowingCallable creation) {
		TextAssertions.assertRejectedAsBlank("productName", creation);
	}

	public static void assertRejectedAsTooLong(int actualLength, ThrowingCallable creation) {
		TextAssertions.assertRejectedAsTooLong("productName", TextSize.SHORT, actualLength, creation);
	}

	public static void assertRejectedAsMultiLine(ThrowingCallable creation) {
		TextAssertions.assertRejectedAsMultiLine("productName", creation);
	}

}
