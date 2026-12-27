package com.vromero.portfolio.catalog_service.product.infrastructure.api.rest.get;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import com.vromero.portfolio.catalog_service.product.application.get.GetProduct;
import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.infrastructure.api.rest.ProductResponse;
import com.vromero.portfolio.catalog_service.product.infrastructure.api.rest.ProductResponseAssembler;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ApiV1Controller;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.DomainName;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ETaggedResponses;

/**
 * Endpoint of the use case that gets a product: {@code GET /api/v1/products/{id}}.
 * <p>
 * Answers {@code 200 OK} with the product, whatever its status, and its ETag, or
 * {@code 304 Not Modified} when {@code If-None-Match} has the current ETag (ADR-0048).
 */
@RestController
public class GetProductController extends ApiV1Controller {

	private final GetProduct getProduct;

	public GetProductController(GetProduct getProduct) {
		this.getProduct = getProduct;
	}

	@GetMapping("/products/{id}")
	public ResponseEntity<ProductResponse> get(
			@PathVariable @DomainName(origin = "productId", target = "id") UUID id) {
		Product product = getProduct.get(id);
		return ETaggedResponses.ok(product.version(), ProductResponseAssembler.toResponse(product));
	}

}
