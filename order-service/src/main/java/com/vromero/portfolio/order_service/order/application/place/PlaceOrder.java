package com.vromero.portfolio.order_service.order.application.place;

import static com.vromero.portfolio.shared_kernel.domain.Validations.requireNonNull;

import java.time.Clock;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionOperations;

import com.vromero.portfolio.order_service.order.domain.CustomerId;
import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.OrderRepository;
import com.vromero.portfolio.order_service.order.domain.address.Address;
import com.vromero.portfolio.order_service.order.domain.event.OrderEvent;
import com.vromero.portfolio.order_service.order.domain.line.OrderLines;
import com.vromero.portfolio.order_service.order.domain.line.ProductsNotAvailableException;
import com.vromero.portfolio.order_service.order.domain.line.RequestedLines;
import com.vromero.portfolio.shared_kernel.application.metrics.Metrics;
import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.domain.aggregate.OutboxPublisher;
import com.vromero.portfolio.shared_kernel.domain.aggregate.Result;

/**
 * Use case: a customer places a new order.
 * <p>
 * Receives the order as scalars, and builds its value objects: every part is validated by the domain, which
 * rejects invalid input with a domain exception. Then it asks the {@link ProductCatalog} for the names and
 * the prices of the products, places the order with them, stores it and publishes its {@code OrderPlaced}
 * event through the outbox, and records it in the business metrics ({@link PlaceOrderMetrics}).
 * <p>
 * The transaction is opened only to store the order, once everything it needs is known, so {@link #place}
 * is not {@code @Transactional}: a slow catalog does not keep a connection to the database busy.
 * <p>
 * Logs each order placed, with its id, its customer and its number of lines: no personal data, such as
 * the address. A rejected order is not logged here: the API logs every error it answers (ADR-0064).
 */
@Service
public class PlaceOrder {

	private static final Logger log = LoggerFactory.getLogger(PlaceOrder.class);

	private final ProductCatalog productCatalog;
	private final OrderRepository orderRepository;
	private final OutboxPublisher outboxPublisher;
	private final PlaceOrderMetrics metrics;
	private final TransactionOperations transaction;
	private final Clock clock;

	public PlaceOrder(ProductCatalog productCatalog, OrderRepository orderRepository,
			OutboxPublisher outboxPublisher, Metrics metrics, TransactionOperations transaction, Clock clock) {
		this.productCatalog = productCatalog;
		this.orderRepository = orderRepository;
		this.outboxPublisher = outboxPublisher;
		this.metrics = new PlaceOrderMetrics(metrics);
		this.transaction = transaction;
		this.clock = clock;
	}

	/**
	 * Places and stores a new order. {@code line2} and {@code region} are optional ({@code null} when
	 * absent); {@code country} is an ISO 3166-1 alpha-2 code (for example, {@code ES}).
	 *
	 * @return the new order as stored, with its version
	 * @throws com.vromero.portfolio.shared_kernel.domain.InvalidValueException if any part is missing
	 * or invalid
	 * @throws ProductsNotAvailableException if any product cannot be bought
	 * @throws ProductCatalogUnavailableException if the names and prices cannot be obtained now
	 */
	public Order place(UUID customerId, List<Line> lines, String line1, String line2, String city, String region,
			String postalCode, String country) {

		// Everything that the customer sent is validated before the catalog is called.
		CustomerId customer = CustomerId.of(customerId);
		RequestedLines requested = Line.toRequestedLines(lines);
		Address shippingAddress = Address.of(line1, line2, city, region, postalCode, country);
		requireNonNull(ValueUtils.of(OrderLines.NAME, requested));

		OrderLines orderLines = await(productCatalog.findAvailable(requested.productIds())).toOrderLines(requested);
		Result<Order, OrderEvent> result = Order.place(customer, orderLines, shippingAddress, clock);

		Order saved = transaction.execute(status -> store(result));
		log.info("Order {} placed by customer {} with {} lines", saved.id(), saved.customerId(),
				saved.lines().value().size());
		return saved;
	}

	/** Waits for the answer, and throws its failure as it is, not wrapped by the future. */
	private static CatalogProducts await(CompletableFuture<CatalogProducts> products) {
		try {
			return products.join();
		}
		catch (CompletionException exception) {
			if (exception.getCause() instanceof RuntimeException failure) {
				throw failure;
			}
			throw exception;
		}
	}

	/** Stores the order and its event, in the current transaction. */
	private Order store(Result<Order, OrderEvent> placed) {
		Order saved = orderRepository.save(placed.value());
		placed.event().ifPresent(outboxPublisher::publish);
		metrics.placed(saved);
		return saved;
	}

}
