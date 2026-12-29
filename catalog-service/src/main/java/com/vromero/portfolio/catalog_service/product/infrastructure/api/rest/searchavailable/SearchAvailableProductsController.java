package com.vromero.portfolio.catalog_service.product.infrastructure.api.rest.searchavailable;

import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.vromero.portfolio.catalog_service.product.application.searchavailable.SearchAvailableProducts;
import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.infrastructure.api.rest.AvailableProductResponse;
import com.vromero.portfolio.catalog_service.product.infrastructure.api.rest.AvailableProductResponseAssembler;
import com.vromero.portfolio.shared_kernel.domain.criteria.Page;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ApiV1Controller;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.CriteriaQueryString;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.DomainName;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.PageResponse;

/**
 * Endpoint of the use case that searches the products that can be bought:
 * {@code GET /api/v1/available-products}. It is the search of the buyers, while
 * {@code GET /api/v1/products} is the one of those who manage the catalog.
 * <p>
 * The criteria are read from the query string ({@link CriteriaQueryString}): filters such as
 * {@code id[in]=...&id[in]=...}, sorts such as {@code sort=priceAmount,asc}, and the page and its size,
 * {@code 0} and {@code 20} by default. Answers {@code 200 OK} with the page of available products,
 * without an ETag, since the results of a search have no version (ADR-0048). A product that is asked for
 * by its id and is not available is left out of the page, not answered as an error.
 */
@RestController
public class SearchAvailableProductsController extends ApiV1Controller {

	private final SearchAvailableProducts searchAvailableProducts;

	public SearchAvailableProductsController(SearchAvailableProducts searchAvailableProducts) {
		this.searchAvailableProducts = searchAvailableProducts;
	}

	@GetMapping("/available-products")
	public PageResponse<AvailableProductResponse> search(
			@RequestParam @DomainName(origin = "criteria.sort.field", target = "sort")
			MultiValueMap<String, String> parameters,
			@RequestParam(defaultValue = "0") @DomainName(origin = "criteria.page", target = "page") int page,
			@RequestParam(defaultValue = "20") @DomainName(origin = "criteria.size", target = "size") int size) {
		Page<Product> products = searchAvailableProducts
				.search(CriteriaQueryString.parse(parameters, page, size));
		return PageResponse.of(products, AvailableProductResponseAssembler::toResponse);
	}

}
