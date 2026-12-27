package com.vromero.portfolio.catalog_service.product.infrastructure.api.rest.discontinue;

import java.util.UUID;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import com.vromero.portfolio.catalog_service.product.application.discontinue.DiscontinueProduct;
import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.infrastructure.api.rest.ProductResponse;
import com.vromero.portfolio.catalog_service.product.infrastructure.api.rest.ProductResponseAssembler;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ApiV1Controller;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.DomainName;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ETaggedResponses;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ETags;

/**
 * Endpoint of the use case that discontinues a product:
 * {@code POST /api/v1/products/{id}/discontinue}, without a body and with the ETag of the product the
 * client read in {@code If-Match}.
 * <p>
 * Answers {@code 200 OK} with the product and its new ETag (ADR-0048). Discontinuing it again changes
 * nothing and answers the product as it is.
 */
@RestController
public class DiscontinueProductController extends ApiV1Controller {

	private final DiscontinueProduct discontinueProduct;

	public DiscontinueProductController(DiscontinueProduct discontinueProduct) {
		this.discontinueProduct = discontinueProduct;
	}

	@PostMapping("/products/{id}/discontinue")
	public ResponseEntity<ProductResponse> discontinue(
			@PathVariable @DomainName(origin = "productId", target = "id") UUID id,
			@RequestHeader(name = HttpHeaders.IF_MATCH, required = false) String ifMatch) {
		Product product = discontinueProduct.discontinue(id, ETags.versionFromIfMatch(ifMatch));
		return ETaggedResponses.ok(product.version(), ProductResponseAssembler.toResponse(product));
	}

}
