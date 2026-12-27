package com.vromero.portfolio.catalog_service.product.infrastructure.api.rest.search;

import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.vromero.portfolio.catalog_service.product.application.search.SearchProducts;
import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.infrastructure.api.rest.ProductResponse;
import com.vromero.portfolio.catalog_service.product.infrastructure.api.rest.ProductResponseAssembler;
import com.vromero.portfolio.shared_kernel.domain.criteria.Page;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ApiV1Controller;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.CriteriaQueryString;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.DomainName;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.PageResponse;

/**
 * Endpoint of the use case that searches products: {@code GET /api/v1/products}.
 * <p>
 * The criteria are read from the query string ({@link CriteriaQueryString}): filters such as
 * {@code name[contains]=shoes&priceAmount[lt]=50}, sorts such as {@code sort=priceAmount,asc}, and the
 * page and its size, {@code 0} and {@code 20} by default. Answers {@code 200 OK} with the page of
 * products, in any status unless a filter restricts it, without an ETag, since the results of a search
 * have no version (ADR-0048).
 */
@RestController
public class SearchProductsController extends ApiV1Controller {

	private final SearchProducts searchProducts;

	public SearchProductsController(SearchProducts searchProducts) {
		this.searchProducts = searchProducts;
	}

	@GetMapping("/products")
	public PageResponse<ProductResponse> search(
			@RequestParam @DomainName(origin = "criteria.sort.field", target = "sort")
			MultiValueMap<String, String> parameters,
			@RequestParam(defaultValue = "0") @DomainName(origin = "criteria.page", target = "page") int page,
			@RequestParam(defaultValue = "20") @DomainName(origin = "criteria.size", target = "size") int size) {
		Page<Product> products = searchProducts.search(CriteriaQueryString.parse(parameters, page, size));
		return PageResponse.of(products, ProductResponseAssembler::toResponse);
	}

}
