package com.vromero.portfolio.catalog_service.product.infrastructure.api.rest.update;

import java.util.UUID;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

import com.vromero.portfolio.catalog_service.product.application.update.UpdateProduct;
import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.infrastructure.api.rest.ProductResponse;
import com.vromero.portfolio.catalog_service.product.infrastructure.api.rest.ProductResponseAssembler;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ApiV1Controller;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.DomainName;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ETaggedResponses;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ETags;

/**
 * Endpoint of the use case that updates a product: {@code PATCH /api/v1/products/{id}}, with the
 * members to change in its body and the ETag of the product the client read in {@code If-Match}.
 * <p>
 * The members that are not sent keep their current value (ADR-0109). Answers {@code 200 OK} with the
 * product and its new ETag (ADR-0048). Sending the data the product already has, or none, changes nothing
 * and answers the product as it is.
 */
@RestController
public class UpdateProductController extends ApiV1Controller {

	private final UpdateProduct updateProduct;

	public UpdateProductController(UpdateProduct updateProduct) {
		this.updateProduct = updateProduct;
	}

	@PatchMapping("/products/{id}")
	public ResponseEntity<ProductResponse> update(
			@PathVariable @DomainName(origin = "productId", target = "id") UUID id,
			@RequestHeader(name = HttpHeaders.IF_MATCH, required = false) String ifMatch,
			@RequestBody UpdateProductRequest request) {
		Product product = updateProduct.update(id, ETags.versionFromIfMatch(ifMatch), request.newName(),
				request.newDescription(), request.newPriceAmount(), request.newPriceCurrency());
		return ETaggedResponses.ok(product.version(), ProductResponseAssembler.toResponse(product));
	}

}
