package com.vromero.portfolio.order_service.utils.mothers.order.api.rest.requestcancellation;

import com.vromero.portfolio.order_service.order.infrastructure.api.rest.requestcancellation.RequestOrderCancellationRequest;
import com.vromero.portfolio.order_service.utils.mothers.order.CancellationReasonMother;

/**
 * Creates {@link RequestOrderCancellationRequest} instances for tests.
 */
public final class RequestOrderCancellationRequestMother {

	private RequestOrderCancellationRequestMother() {
	}

	public static RequestOrderCancellationRequest random() {
		return withReason(CancellationReasonMother.validValue());
	}

	/** A request with a reason other than the one of {@link #random()}. */
	public static RequestOrderCancellationRequest other() {
		return withReason(CancellationReasonMother.other().value());
	}

	/** A request with the given reason, which may be missing or invalid. */
	public static RequestOrderCancellationRequest withReason(String reason) {
		return new RequestOrderCancellationRequest(reason);
	}

}
