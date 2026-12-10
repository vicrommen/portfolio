package com.vromero.portfolio.order_service.utils.assertions.order.api.rest;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import com.vromero.portfolio.order_service.order.domain.line.OrderLine;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.OrderLineResponse;
import com.vromero.portfolio.shared_kernel.utils.assertions.api.rest.MoneyResponseAssertions;

/**
 * Reusable assertions for {@link OrderLineResponse}.
 */
public final class OrderLineResponseAssertions {

	private OrderLineResponseAssertions() {
	}

	/** The response represents the line: the value of every part and its total. */
	public static void assertRepresents(OrderLine expected, OrderLineResponse actual) {
		assertThat(actual).isNotNull();
		assertThat(actual.productId()).isEqualTo(expected.productId().value());
		assertThat(actual.productName()).isEqualTo(expected.productName().value());
		MoneyResponseAssertions.assertRepresents(expected.unitPrice(), actual.unitPrice());
		assertThat(actual.quantity()).isEqualTo(expected.quantity().value());
		MoneyResponseAssertions.assertRepresents(expected.total(), actual.total());
	}

	/** The responses represent the lines, one each, in the same order. */
	public static void assertRepresent(List<OrderLine> expected, List<OrderLineResponse> actual) {
		assertThat(actual).hasSameSizeAs(expected);
		for (int index = 0; index < expected.size(); index++) {
			assertRepresents(expected.get(index), actual.get(index));
		}
	}

}
