package com.vromero.portfolio.catalog_service.utils.mothers.product;

import com.vromero.portfolio.catalog_service.product.domain.detail.ProductName;
import com.vromero.portfolio.shared_kernel.domain.text.TextSize;
import com.vromero.portfolio.shared_kernel.utils.mothers.TextMother;

/**
 * Creates {@link ProductName} instances and product name inputs for tests.
 */
public final class ProductNameMother {

	private ProductNameMother() {
	}

	public static ProductName random() {
		return ProductName.of(validValue());
	}

	public static ProductName withValue(String value) {
		return ProductName.of(value);
	}

	/** Other than {@link #random()}. */
	public static ProductName other() {
		return ProductName.of("Trail running shoes");
	}

	public static String validValue() {
		return "Running shoes";
	}

	public static String validValueWithSurroundingSpaces() {
		return TextMother.withSurroundingSpaces(validValue());
	}

	public static String blankValue() {
		return TextMother.blank();
	}

	public static String valueOfMaximumLength() {
		return TextMother.ofMaximumLength(TextSize.SHORT);
	}

	public static String tooLongValue() {
		return TextMother.tooLongFor(TextSize.SHORT);
	}

	public static String multiLineValue() {
		return TextMother.multiLine();
	}

}
