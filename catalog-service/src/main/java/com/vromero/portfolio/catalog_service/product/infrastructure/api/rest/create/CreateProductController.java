package com.vromero.portfolio.catalog_service.product.infrastructure.api.rest.create;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.vromero.portfolio.catalog_service.product.application.create.CreateProduct;
import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.infrastructure.api.rest.ProductResponse;
import com.vromero.portfolio.catalog_service.product.infrastructure.api.rest.ProductResponseAssembler;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ApiV1Controller;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ETaggedResponses;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.MoneyRequest;

/**
 * Endpoint of the use case that creates a product: {@code POST /api/v1/products}.
 * <p>
 * Answers {@code 201 Created} with the new product, its location and its ETag (ADR-0048). The request
 * is not validated here: the domain rejects missing or invalid parts (ADR-0050).
 */
@RestController
public class CreateProductController extends ApiV1Controller {

	private final CreateProduct createProduct;

	public CreateProductController(CreateProduct createProduct) {
		this.createProduct = createProduct;
	}

	@PostMapping("/products")
	public ResponseEntity<ProductResponse> create(@RequestBody CreateProductRequest request) {
		MoneyRequest price = request.priceOrEmpty();

		Product product = createProduct.create(request.name(), request.description(), price.amount(),
				price.currency());

		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}")
				.buildAndExpand(product.id().value())
				.toUri();
		return ETaggedResponses.created(location, product.version(), ProductResponseAssembler.toResponse(product));
	}

}
