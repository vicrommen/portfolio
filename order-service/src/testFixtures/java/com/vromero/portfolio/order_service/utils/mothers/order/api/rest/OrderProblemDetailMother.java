package com.vromero.portfolio.order_service.utils.mothers.order.api.rest;

import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import com.vromero.portfolio.shared_kernel.utils.mothers.api.rest.ProblemDetailMother;

/**
 * Creates the error responses of the order API that are shared by several endpoints, written with
 * literal codes and details, never with the constants of the service (ADR-0051).
 */
public final class OrderProblemDetailMother {

	/** The path of the search of orders, the instance of its problems. */
	private static final String SEARCH = "/api/v1/orders";

	private OrderProblemDetailMother() {
	}

	/** A search of orders with a part of its query string of a wrong format, named as it was sent. */
	public static ProblemDetail searchWithInvalidFormat(String field) {
		return ProblemDetailMother.invalidFormat(field, SEARCH);
	}

	/** A search of orders with a value of its query string that breaks a rule of the domain. */
	public static ProblemDetail searchWithInvalidValue(String code, String field, String detail) {
		return ProblemDetailMother.invalidValue(code, field, detail, SEARCH);
	}

	/**
	 * The id of the path of the request is a UUID, but not of version 4, as the ids of orders are,
	 * answered to a request to the given path. It is named as the variable of the path.
	 */
	public static ProblemDetail idNotVersion4(UUID id, String instance) {
		return ProblemDetailMother.notVersion4Uuid("id", id, instance);
	}

	/** The order with the given id does not exist, answered to a request to the given path. */
	public static ProblemDetail notFound(UUID id, String instance) {
		return ProblemDetailMother.of(HttpStatus.NOT_FOUND, "order.not-found", "order " + id + " does not exist",
				instance);
	}

	/** An order cannot be placed because the given products are not available. */
	public static ProblemDetail productsNotAvailable(UUID... productIds) {
		return ProblemDetailMother.of(HttpStatus.CONFLICT, "order.products-not-available",
				"order cannot be placed with products that are not available: "
						+ Stream.of(productIds).map(UUID::toString).collect(Collectors.joining(", ")),
				"/api/v1/orders");
	}

	/** An order cannot be placed because the catalog cannot answer now. */
	public static ProblemDetail catalogUnavailable() {
		return ProblemDetailMother.of(HttpStatus.SERVICE_UNAVAILABLE, "product-catalog.unavailable",
				"The product catalog is not available now, so the order was not placed: retry it later",
				"/api/v1/orders");
	}

	/** The cancellation of an order cannot be requested in its status, answered to the given path. */
	public static ProblemDetail cancellationNotAllowed(String status, String instance) {
		return ProblemDetailMother.of(HttpStatus.CONFLICT, "order.status-not-allowed",
				"cancellation cannot be requested in status " + status, instance);
	}

	/** The shipping address of an order cannot be changed in its status, answered to the given path. */
	public static ProblemDetail shippingAddressChangeNotAllowed(String status, String instance) {
		return ProblemDetailMother.of(HttpStatus.CONFLICT, "order.status-not-allowed",
				"shippingAddress cannot be changed in status " + status, instance);
	}

}
