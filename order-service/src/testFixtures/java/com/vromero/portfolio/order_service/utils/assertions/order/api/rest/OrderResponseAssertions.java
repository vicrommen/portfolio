package com.vromero.portfolio.order_service.utils.assertions.order.api.rest;

import static org.assertj.core.api.Assertions.assertThat;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.test.web.servlet.client.RestTestClient.ResponseSpec;

import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.status.CancellationReason;
import com.vromero.portfolio.order_service.order.domain.status.RejectionReason;
import com.vromero.portfolio.order_service.order.infrastructure.api.rest.OrderResponse;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.criteria.Page;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.PageResponse;
import com.vromero.portfolio.shared_kernel.utils.assertions.api.rest.MoneyResponseAssertions;
import com.vromero.portfolio.shared_kernel.utils.assertions.api.rest.PageResponseAssertions;

/**
 * Reusable assertions for {@link OrderResponse}.
 */
public final class OrderResponseAssertions {

	private static final ParameterizedTypeReference<PageResponse<OrderResponse>> PAGE_OF_ORDERS =
			new ParameterizedTypeReference<>() {
			};

	private OrderResponseAssertions() {
	}

	/**
	 * The response represents the order: the value of every part, its lines in the same order, the
	 * name of its status, and {@code null} for the reasons it does not have.
	 */
	public static void assertRepresents(Order expected, OrderResponse actual) {
		assertThat(actual).isNotNull();
		assertThat(actual.id()).isEqualTo(expected.id().value());
		assertThat(actual.customerId()).isEqualTo(expected.customerId().value());
		assertThat(actual.status()).isEqualTo(expected.status().name());
		OrderLineResponseAssertions.assertRepresent(expected.lines().value(), actual.lines());
		MoneyResponseAssertions.assertRepresents(expected.total(), actual.total());
		AddressResponseAssertions.assertRepresents(expected.shippingAddress(), actual.shippingAddress());
		assertThat(actual.cancellationReason())
				.isEqualTo(ValueUtils.ofNullable(expected.cancellationReason(), CancellationReason::value));
		assertThat(actual.rejectionReason())
				.isEqualTo(ValueUtils.ofNullable(expected.rejectionReason(), RejectionReason::value));
		assertThat(actual.createdAt()).isEqualTo(expected.createdAt().value());
		assertThat(actual.updatedAt()).isEqualTo(expected.updatedAt().value());
	}

	/**
	 * The response answers the page of orders: {@code 200 OK}, as JSON, without an {@code ETag}, and each
	 * order represented by the response in the same position, with the same page, size, total of items
	 * and number of pages.
	 */
	public static void assertAnswersPage(Page<Order> expected, ResponseSpec actual) {
		PageResponseAssertions.assertAnswers(expected, actual, PAGE_OF_ORDERS,
				OrderResponseAssertions::assertRepresents);
	}

	/** The responses are of different orders. */
	public static void assertNotSameOrder(OrderResponse unexpected, OrderResponse actual) {
		assertThat(actual).isNotNull();
		assertThat(actual.id()).isNotEqualTo(unexpected.id());
	}

}
