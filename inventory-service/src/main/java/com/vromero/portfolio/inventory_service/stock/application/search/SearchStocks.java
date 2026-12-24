package com.vromero.portfolio.inventory_service.stock.application.search;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.inventory_service.stock.domain.Stock;
import com.vromero.portfolio.inventory_service.stock.domain.StockQueryRepository;
import com.vromero.portfolio.shared_kernel.domain.criteria.Criteria;
import com.vromero.portfolio.shared_kernel.domain.criteria.Page;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValidatedCriteria;

/**
 * Use case: search stocks, one page at a time (ADR-0039), without locking them (inventory ADR-0006).
 * <p>
 * Receives the search as a {@link Criteria} of the shared kernel, which adapters build (ADR-0043),
 * checks its fields, operators and values against {@link SearchStocksWhiteList} (ADR-0062), and
 * returns the page that the read repository finds.
 * <p>
 * Logs each search at {@code DEBUG}, with its criteria and the number of stocks found: a read changes
 * nothing, so it is only of interest when looking into a problem. The searchable fields of the white
 * list hold no personal data, so the criteria are logged whole. A rejected search is not logged here:
 * the API logs every error it answers (ADR-0064).
 */
@Service
public class SearchStocks {

	private static final Logger log = LoggerFactory.getLogger(SearchStocks.class);

	private final StockQueryRepository stockQueryRepository;

	public SearchStocks(StockQueryRepository stockQueryRepository) {
		this.stockQueryRepository = stockQueryRepository;
	}

	/**
	 * The page of stocks that meet every filter of the criteria, sorted by its sorts and then by the id
	 * of the product. The searchable fields are those of {@link SearchStocksWhiteList}.
	 *
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if a filter or a sort
	 * uses a field, an operator or a value that the white list does not accept
	 */
	@Transactional(readOnly = true)
	public Page<Stock> search(Criteria criteria) {
		ValidatedCriteria validated = criteria.validate(SearchStocksWhiteList.instance());
		Page<Stock> page = stockQueryRepository.search(validated);
		log.debug("Stocks searched with {}: {} of {} found", validated, page.items().size(), page.totalItems());
		return page;
	}

}
