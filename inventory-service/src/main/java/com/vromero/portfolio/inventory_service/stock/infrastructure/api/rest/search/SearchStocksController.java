package com.vromero.portfolio.inventory_service.stock.infrastructure.api.rest.search;

import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.vromero.portfolio.inventory_service.stock.application.search.SearchStocks;
import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.infrastructure.api.rest.StockResponse;
import com.vromero.portfolio.inventory_service.stock.infrastructure.api.rest.StockResponseAssembler;
import com.vromero.portfolio.shared_kernel.domain.criteria.Page;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.ApiV1Controller;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.CriteriaQueryString;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.DomainName;
import com.vromero.portfolio.shared_kernel.infrastructure.api.rest.PageResponse;

/**
 * Endpoint of the use case that searches stocks: {@code GET /api/v1/stocks}.
 * <p>
 * The criteria are read from the query string ({@link CriteriaQueryString}): filters such as
 * {@code productName[contains]=shoes&quantity[lt]=10}, sorts such as {@code sort=quantity,asc}, and the
 * page and its size, {@code 0} and {@code 20} by default. Answers {@code 200 OK} with the page of
 * stocks, without an ETag, since the results of a search have no version (ADR-0048).
 */
@RestController
public class SearchStocksController extends ApiV1Controller {

	private final SearchStocks searchStocks;

	public SearchStocksController(SearchStocks searchStocks) {
		this.searchStocks = searchStocks;
	}

	@GetMapping("/stocks")
	public PageResponse<StockResponse> search(
			@RequestParam @DomainName(origin = "criteria.sort.field", target = "sort")
			MultiValueMap<String, String> parameters,
			@RequestParam(defaultValue = "0") @DomainName(origin = "criteria.page", target = "page") int page,
			@RequestParam(defaultValue = "20") @DomainName(origin = "criteria.size", target = "size") int size) {
		Page<Stock> stocks = searchStocks.search(CriteriaQueryString.parse(parameters, page, size));
		return PageResponse.of(stocks, StockResponseAssembler::toResponse);
	}

}
