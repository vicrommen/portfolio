package com.vromero.portfolio.catalog_service.product.application.searchavailable;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.domain.ProductQueryRepository;
import com.vromero.portfolio.catalog_service.product.domain.status.ProductStatus;
import com.vromero.portfolio.shared_kernel.domain.criteria.Criteria;
import com.vromero.portfolio.shared_kernel.domain.criteria.FilterOperator;
import com.vromero.portfolio.shared_kernel.domain.criteria.Page;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValidatedCriteria;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValidatedFilter;

/**
 * Use case: search the products that can be bought, one page at a time (ADR-0039).
 * <p>
 * Receives the search as a {@link Criteria} of the shared kernel, which adapters build (ADR-0043),
 * checks its fields, operators and values against {@link SearchAvailableProductsWhiteList} (ADR-0062),
 * narrows it to the available products, and returns the page that the read repository finds.
 * <p>
 * Logs each search at {@code DEBUG}, with its criteria and the number of products found: a read changes
 * nothing, so it is only of interest when looking into a problem. The searchable fields of the white
 * list hold no personal data, so the criteria are logged whole. A rejected search is not logged here:
 * the API logs every error it answers (ADR-0064).
 */
@Service
public class SearchAvailableProducts {

	private static final Logger log = LoggerFactory.getLogger(SearchAvailableProducts.class);

	/** Set by the use case, never by the caller: the status is not in the white list. */
	private static final ValidatedFilter AVAILABLE =
			ValidatedFilter.of("status", FilterOperator.EQ, ProductStatus.AVAILABLE);

	private final ProductQueryRepository productQueryRepository;

	public SearchAvailableProducts(ProductQueryRepository productQueryRepository) {
		this.productQueryRepository = productQueryRepository;
	}

	/**
	 * The page of available products that meet every filter of the criteria, sorted by its sorts and then
	 * by id. The searchable fields are those of {@link SearchAvailableProductsWhiteList}.
	 * <p>
	 * A discontinued product is never found nor counted, not even by its id. Prices are compared and
	 * sorted by their amount, whatever their currency: a caller that wants a single currency filters by
	 * it.
	 *
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if a filter or a sort
	 * uses a field, an operator or a value that the white list does not accept
	 */
	@Transactional(readOnly = true)
	public Page<Product> search(Criteria criteria) {
		ValidatedCriteria validated = criteria.validate(SearchAvailableProductsWhiteList.instance()).add(AVAILABLE);
		Page<Product> page = productQueryRepository.search(validated);
		log.debug("Available products searched with {}: {} of {} found", validated, page.items().size(),
				page.totalItems());
		return page;
	}

}
