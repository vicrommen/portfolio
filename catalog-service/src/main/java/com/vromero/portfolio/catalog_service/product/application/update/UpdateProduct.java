package com.vromero.portfolio.catalog_service.product.application.update;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.Currency;
import java.util.Optional;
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
import com.vromero.portfolio.catalog_service.product.domain.detail.Description;
import com.vromero.portfolio.catalog_service.product.domain.detail.ProductName;
import com.vromero.portfolio.catalog_service.product.domain.event.ProductEvent;
import com.vromero.portfolio.shared_kernel.domain.aggregate.OutboxPublisher;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Version;

/**
 * Use case: the name, the description or the price of a product are changed, one or several at once.
 * <p>
 * A discontinued product can be updated too, and stays discontinued: its data can be brought up to date
 * before it is made available again, so it is never on sale with outdated data.
 * <p>
 * Loads the product, updates it on top of the version the client read and, only if it changed, stores
 * it and publishes its {@code ProductUpdated} event through the outbox, in one transaction (ADR-0035).
 * The product is stored only if that version is still the stored one (ADR-0036).
 * <p>
 * Logs each product updated, with its id, its status and its new version, and at {@code DEBUG} each
 * request that leaves the product unchanged, such as a repeated request. A rejected request is not
 * logged here: the API logs every error it answers (ADR-0064).
 */
@Service
public class UpdateProduct {

	private static final Logger log = LoggerFactory.getLogger(UpdateProduct.class);

	private final ProductQueryRepository productQueryRepository;
	private final ProductRepository productRepository;
	private final OutboxPublisher outboxPublisher;
	private final Clock clock;

	public UpdateProduct(ProductQueryRepository productQueryRepository, ProductRepository productRepository,
			OutboxPublisher outboxPublisher, Clock clock) {
		this.productQueryRepository = productQueryRepository;
		this.productRepository = productRepository;
		this.outboxPublisher = outboxPublisher;
		this.clock = clock;
	}

	/**
	 * Changes the name, the description and the price of the product, whatever its status, based on the
	 * version of the product that the client read. Each of them is optional: an empty one keeps its current
	 * value. The amount and the currency of the price can change on their own, and the resulting price must
	 * be above zero and have no more decimals than its currency uses.
	 *
	 * @return the product as stored, with its new version, or unchanged, with its current version, if it
	 * already had the given data or none was given
	 * @throws ProductNotFoundException if the product does not exist
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if the id is invalid, or
	 * the version is missing or invalid, or any of the given data or the resulting price is invalid
	 */
	@Transactional
	public Product update(UUID productId, Long expectedVersion, Optional<String> name,
			Optional<String> description, Optional<BigDecimal> priceAmount, Optional<Currency> priceCurrency) {
		ProductId id = ProductId.of(productId);
		Product product = productQueryRepository.findById(id).orElseThrow(() -> new ProductNotFoundException(id));

		Result<Product, ProductEvent> result = product.update(
				Version.of(expectedVersion),
				name.map(ProductName::of),
				description.map(Description::of),
				priceAmount,
				priceCurrency,
				clock);

		if (!result.changed()) {
			log.debug("Product {} unchanged: it already had the given data, in version {}", product.id(),
					product.version());
			return result.value();
		}
		Product saved = productRepository.save(result.value());
		result.event().ifPresent(outboxPublisher::publish);
		log.info("Product {} updated in status {}, in version {}", saved.id(), saved.status(), saved.version());
		return saved;
	}

}
