package com.vromero.portfolio.catalog_service.product.application.get;

import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.domain.ProductId;
import com.vromero.portfolio.catalog_service.product.domain.ProductNotFoundException;
import com.vromero.portfolio.catalog_service.product.domain.ProductQueryRepository;

/**
 * Use case: get a product, whatever its status, with the version that a client sends back when it
 * changes it (ADR-0036).
 * <p>
 * Logs each product read at {@code DEBUG}: a read changes nothing, so it is only of interest when
 * looking into a problem. A product that does not exist is not logged here: the API logs every error it
 * answers (ADR-0064).
 */
@Service
public class GetProduct {

	private static final Logger log = LoggerFactory.getLogger(GetProduct.class);

	private final ProductQueryRepository productQueryRepository;

	public GetProduct(ProductQueryRepository productQueryRepository) {
		this.productQueryRepository = productQueryRepository;
	}

	/**
	 * The product with that id, which is never {@code null}, with its stored version.
	 *
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if the id is invalid
	 * @throws ProductNotFoundException if the product does not exist
	 */
	@Transactional(readOnly = true)
	public Product get(UUID productId) {
		ProductId id = ProductId.of(productId);
		Product product = productQueryRepository.findById(id).orElseThrow(() -> new ProductNotFoundException(id));
		log.debug("Product {} read in status {} with version {}", product.id(), product.status(), product.version());
		return product;
	}

}
