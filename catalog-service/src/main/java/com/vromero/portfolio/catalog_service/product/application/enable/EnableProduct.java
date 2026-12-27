package com.vromero.portfolio.catalog_service.product.application.enable;

import java.time.Clock;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.domain.ProductId;
import com.vromero.portfolio.catalog_service.product.domain.ProductNotFoundException;
import com.vromero.portfolio.catalog_service.product.domain.ProductQueryRepository;
import com.vromero.portfolio.catalog_service.product.domain.ProductRepository;
import com.vromero.portfolio.catalog_service.product.domain.event.ProductEvent;
import com.vromero.portfolio.shared_kernel.domain.aggregate.OutboxPublisher;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Version;

/**
 * Use case: a discontinued product is made available again.
 * <p>
 * Loads the product, enables it on top of the version the client read and, only if it changed, stores
 * it and publishes its {@code ProductEnabled} event through the outbox, in one transaction (ADR-0035).
 * The product is stored only if that version is still the stored one (ADR-0036).
 * <p>
 * Logs each product enabled, with its id and its new version, and at {@code DEBUG} each request
 * that leaves the product unchanged, such as a repeated request. A rejected request is not logged here:
 * the API logs every error it answers (ADR-0064).
 */
@Service
public class EnableProduct {

	private static final Logger log = LoggerFactory.getLogger(EnableProduct.class);

	private final ProductQueryRepository productQueryRepository;
	private final ProductRepository productRepository;
	private final OutboxPublisher outboxPublisher;
	private final Clock clock;

	public EnableProduct(ProductQueryRepository productQueryRepository, ProductRepository productRepository,
			OutboxPublisher outboxPublisher, Clock clock) {
		this.productQueryRepository = productQueryRepository;
		this.productRepository = productRepository;
		this.outboxPublisher = outboxPublisher;
		this.clock = clock;
	}

	/**
	 * Makes the product available again, based on the version of the product that the client read.
	 *
	 * @return the product as stored, with its new version, or unchanged, with its current version, if it
	 * was already available
	 * @throws ProductNotFoundException if the product does not exist
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if the id is invalid, or
	 * the version is missing or invalid
	 */
	@Transactional
	public Product enable(UUID productId, Long expectedVersion) {
		ProductId id = ProductId.of(productId);
		Product product = productQueryRepository.findById(id).orElseThrow(() -> new ProductNotFoundException(id));

		Result<Product, ProductEvent> result = product.enable(Version.of(expectedVersion), clock);

		if (!result.changed()) {
			log.debug("Product {} unchanged: it was already available, in version {}", product.id(),
					product.version());
			return result.value();
		}
		Product saved = productRepository.save(result.value());
		result.event().ifPresent(outboxPublisher::publish);
		log.info("Product {} enabled, in version {}", saved.id(), saved.version());
		return saved;
	}

}
