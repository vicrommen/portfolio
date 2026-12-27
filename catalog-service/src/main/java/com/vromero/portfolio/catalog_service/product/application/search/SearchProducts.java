package com.vromero.portfolio.catalog_service.product.application.search;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.domain.ProductQueryRepository;
import com.vromero.portfolio.shared_kernel.domain.criteria.Criteria;
import com.vromero.portfolio.shared_kernel.domain.criteria.Page;
import com.vromero.portfolio.shared_kernel.domain.criteria.ValidatedCriteria;

/**
 * Use case: search the products of the catalog, one page at a time (ADR-0039).
 * <p>
 * Receives the search as a {@link Criteria} of the shared kernel, which adapters build (ADR-0043),
 * checks its fields, operators and values against {@link SearchProductsWhiteList} (ADR-0062), and
 * returns the page that the read repository finds.
 * <p>
 * Logs each search at {@code DEBUG}, with its criteria and the number of products found: a read changes
 * nothing, so it is only of interest when looking into a problem. The searchable fields of the white
 * list hold no personal data, so the criteria are logged whole. A rejected search is not logged here:
 * the API logs every error it answers (ADR-0064).
 */
@Service
public class SearchProducts {

	private static final Logger log = LoggerFactory.getLogger(SearchProducts.class);

	private final ProductQueryRepository productQueryRepository;

	public SearchProducts(ProductQueryRepository productQueryRepository) {
		this.productQueryRepository = productQueryRepository;
	}

	/**
	 * The page of products that meet every filter of the criteria, sorted by its sorts and then by id.
	 * The searchable fields are those of {@link SearchProductsWhiteList}.
	 * <p>
	 * Products in any status are found, unless a filter restricts it. Prices are compared and sorted by
	 * their amount, whatever their currency: a caller that wants a single currency filters by it.
	 *
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if a filter or a sort
	 * uses a field, an operator or a value that the white list does not accept
	 */
	@Transactional(readOnly = true)
	public Page<Product> search(Criteria criteria) {
		ValidatedCriteria validated = criteria.validate(SearchProductsWhiteList.instance());
		Page<Product> page = productQueryRepository.search(validated);
		log.debug("Products searched with {}: {} of {} found", validated, page.items().size(), page.totalItems());
		return page;
	}

}
