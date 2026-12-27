package com.vromero.portfolio.catalog_service.utils.mothers.product.api.rest;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import com.vromero.portfolio.shared_kernel.utils.mothers.api.rest.ProblemDetailMother;

/**
 * Creates the error responses of the product API, written with literal codes and details, never with
 * the constants of the service (ADR-0051).
 */
public final class ProductProblemDetailMother {

	private ProductProblemDetailMother() {
	}

	/**
	 * The id of the path of the request is a UUID, but not of version 4, as the ids of products are,
	 * answered to a request to the given path. It is named as the variable of the path.
	 */
	public static ProblemDetail idNotVersion4(UUID id, String instance) {
		return ProblemDetailMother.notVersion4Uuid("id", id, instance);
	}

	/** The product with the given id does not exist, answered to a request to the given path. */
	public static ProblemDetail notFound(UUID id, String instance) {
		return ProblemDetailMother.of(HttpStatus.NOT_FOUND, "product.not-found", "product " + id + " does not exist",
				instance);
	}

}
