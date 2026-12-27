package com.vromero.portfolio.catalog_service.product.application.create;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.Currency;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.catalog_service.product.domain.ProductRepository;
import com.vromero.portfolio.catalog_service.product.domain.detail.Description;
import com.vromero.portfolio.catalog_service.product.domain.detail.ProductName;
import com.vromero.portfolio.catalog_service.product.domain.event.ProductEvent;
import com.vromero.portfolio.catalog_service.product.domain.price.Price;
import com.vromero.portfolio.shared_kernel.domain.aggregate.OutboxPublisher;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;

/**
 * Use case: a new product is added to the catalog, available.
 * <p>
 * Receives the product as scalars, builds its value objects, creates it, stores it and publishes its
 * {@code ProductCreated} event through the outbox, in one transaction. Every part is validated by the
 * domain, which rejects invalid input with a domain exception.
 * <p>
 * It is not idempotent: every call creates another product, even with the same data (ADR-0031).
 * <p>
 * Logs each product created, with its id and its version. A rejected product is not logged here: the
 * API logs every error it answers (ADR-0064).
 */
@Service
public class CreateProduct {

	private static final Logger log = LoggerFactory.getLogger(CreateProduct.class);

	private final ProductRepository productRepository;
	private final OutboxPublisher outboxPublisher;
	private final Clock clock;

	public CreateProduct(ProductRepository productRepository, OutboxPublisher outboxPublisher, Clock clock) {
		this.productRepository = productRepository;
		this.outboxPublisher = outboxPublisher;
		this.clock = clock;
	}

	/**
	 * Creates and stores a new product, with a generated id. Every part is mandatory, and the price must
	 * be above zero.
	 *
	 * @return the new product as stored, with its version
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if any part is missing
	 * or invalid
	 */
	@Transactional
	public Product create(String name, String description, BigDecimal priceAmount, Currency priceCurrency) {
		Result<Product, ProductEvent> result = Product.create(
				ProductName.of(name),
				Description.of(description),
				Price.of(priceAmount, priceCurrency),
				clock);

		Product saved = productRepository.save(result.value());
		result.event().ifPresent(outboxPublisher::publish);
		log.info("Product {} created, in version {}", saved.id(), saved.version());
		return saved;
	}

}
