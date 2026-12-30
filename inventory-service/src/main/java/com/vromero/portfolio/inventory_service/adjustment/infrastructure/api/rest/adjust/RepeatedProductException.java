package com.vromero.portfolio.inventory_service.adjustment.infrastructure.api.rest.adjust;

import java.util.UUID;

import org.springframework.http.HttpStatus;

import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ApiException;

/**
 * Raised when a request adjusts the stock of the same product more than once: the list cannot be
 * converted into one change per product without losing one of them. It names the whole list, since none
 * of the repeated elements is the wrong one.
 */
public class RepeatedProductException extends ApiException {

	public static final String CODE = "request.repeated-product";

	RepeatedProductException(UUID productId) {
		super(HttpStatus.BAD_REQUEST, CODE, "adjustments",
				"adjustments must not repeat a product, but repeated " + productId);
	}

}
