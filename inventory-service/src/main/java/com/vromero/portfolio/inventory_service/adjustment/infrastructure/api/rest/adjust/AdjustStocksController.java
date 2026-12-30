package com.vromero.portfolio.inventory_service.adjustment.infrastructure.api.rest.adjust;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import com.vromero.portfolio.inventory_service.adjustment.application.adjust.AdjustStocks;
import com.vromero.portfolio.inventory_service.adjustment.domain.Adjustment;
import com.vromero.portfolio.inventory_service.adjustment.infrastructure.api.rest.AdjustmentResponse;
import com.vromero.portfolio.inventory_service.adjustment.infrastructure.api.rest.AdjustmentResponseAssembler;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ApiV1Controller;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.DomainName;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ETaggedResponses;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.IdempotencyKeys;

/**
 * Endpoint of the use case that adjusts the stocks of several products, all of them or none:
 * {@code POST /api/v1/stocks/adjustments}, with the id of the operation in {@code Idempotency-Key}.
 * <p>
 * Answers {@code 200 OK} with the adjustment and its ETag (ADR-0048). Sending the same request again with the
 * same key changes nothing and gets the same answer. It needs no {@code If-Match}: a change is
 * relative, so it does not depend on the quantity the client read (inventory ADR-0006).
 */
@RestController
public class AdjustStocksController extends ApiV1Controller {

	private final AdjustStocks adjustStocks;

	public AdjustStocksController(AdjustStocks adjustStocks) {
		this.adjustStocks = adjustStocks;
	}

	@PostMapping("/stocks/adjustments")
	public ResponseEntity<AdjustmentResponse> adjust(
			@RequestHeader(name = IdempotencyKeys.HEADER, required = false)
			@DomainName(origin = "adjustmentId", target = IdempotencyKeys.HEADER) String idempotencyKey,
			@RequestBody AdjustStocksRequest request) {
		Adjustment adjustment = adjustStocks.adjust(IdempotencyKeys.fromHeader(idempotencyKey), request.toChanges());
		return ETaggedResponses.ok(adjustment.version(), AdjustmentResponseAssembler.toResponse(adjustment));
	}

}
