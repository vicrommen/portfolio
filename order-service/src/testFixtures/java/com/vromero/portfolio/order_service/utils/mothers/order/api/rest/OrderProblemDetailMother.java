package com.vromero.portfolio.order_service.utils.mothers.order.api.rest;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import com.vromero.portfolio.shared_kernel.utils.mothers.api.rest.ProblemDetailMother;

/**
 * Creates the error responses of the order API that are shared by several endpoints, written with
 * literal codes and details, never with the constants of the service (ADR-0051).
 */
public final class OrderProblemDetailMother {

	private OrderProblemDetailMother() {
	}

	/**
	 * The id of the path of the request is a UUID, but not of version 4, as the ids of orders are,
	 * answered to a request to the given path. It is named as the variable of the path.
	 */
	public static ProblemDetail idNotVersion4(UUID id, String instance) {
		return ProblemDetailMother.ofField(HttpStatus.BAD_REQUEST, "value.invalid-uuid", "id",
				"id must be a version 4 UUID, but was version " + id.version() + ": " + id, instance);
	}

	/** The order with the given id does not exist, answered to a request to the given path. */
	public static ProblemDetail notFound(UUID id, String instance) {
		return ProblemDetailMother.of(HttpStatus.NOT_FOUND, "order.not-found", "order " + id + " does not exist",
				instance);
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
