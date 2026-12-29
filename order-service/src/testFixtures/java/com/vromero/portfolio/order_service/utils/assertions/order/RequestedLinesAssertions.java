package com.vromero.portfolio.order_service.utils.assertions.order;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.stream.Collectors;

import org.assertj.core.api.ThrowableAssert.ThrowingCallable;

import com.vromero.portfolio.order_service.order.domain.line.ProductId;
import com.vromero.portfolio.order_service.order.domain.line.ProductsNotAvailableException;
import com.vromero.portfolio.order_service.order.domain.line.RequestedLine;
import com.vromero.portfolio.order_service.order.domain.line.RequestedLines;
import com.vromero.portfolio.order_service.order.domain.line.TooManyProductsException;
import com.vromero.portfolio.shared_kernel.utils.assertions.ListsAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValidationsAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions;

/**
 * Reusable assertions for {@link RequestedLines} and its lines. The generic list rules come from the shared
 * assertions.
 */
public final class RequestedLinesAssertions {

	private static final String NAME = "lines";

	private RequestedLinesAssertions() {
	}

	public static void assertContainsExactly(List<RequestedLine> expected, RequestedLines actual) {
		assertThat(actual.value()).containsExactlyElementsOf(expected);
	}

	public static void assertHasProducts(List<ProductId> expected, RequestedLines actual) {
		assertThat(actual.productIds()).containsExactlyElementsOf(expected);
	}

	public static void assertCannotBeModified(RequestedLines actual) {
		assertThatThrownBy(() -> actual.value().clear()).isInstanceOf(UnsupportedOperationException.class);
	}

	public static void assertEquals(RequestedLines expected, RequestedLines actual) {
		ValueObjectAssertions.assertEquals(expected, actual);
	}

	public static void assertEquals(RequestedLine expected, RequestedLine actual) {
		ValueObjectAssertions.assertEquals(expected, actual);
	}

	public static void assertNotEquals(RequestedLine unexpected, RequestedLine actual) {
		ValueObjectAssertions.assertNotEquals(unexpected, actual);
	}

	public static void assertRejectedAsMissing(String part, ThrowingCallable creation) {
		ValidationsAssertions.assertRejectedAsNull(part, creation);
	}

	public static void assertRejectedAsEmpty(ThrowingCallable creation) {
		ListsAssertions.assertRejectedAsEmpty(NAME, creation);
	}

	public static void assertRejectedAsNullLine(int index, ThrowingCallable creation) {
		ListsAssertions.assertRejectedAsNullElement(NAME, index, creation);
	}

	/** The products are rejected as not available, all of them named, in their order. */
	public static void assertRejectedAsNotAvailable(List<ProductId> expected, ThrowingCallable conversion) {
		assertThatThrownBy(conversion).isInstanceOfSatisfying(ProductsNotAvailableException.class,
				exception -> assertThat(exception.code()).isEqualTo("order.products-not-available"))
				.hasMessage("order cannot be placed with products that are not available: "
						+ expected.stream().map(ProductId::toString).collect(Collectors.joining(", ")));
	}

	public static void assertRejectedAsTooManyProducts(int products, ThrowingCallable creation) {
		ValueObjectAssertions.assertRejected(TooManyProductsException.class, TooManyProductsException.CODE, NAME,
				"lines must have at most 100 different products, but had " + products
						+ ": remove some of them, or split the order into several",
				creation);
	}

}
