package com.vromero.portfolio.order_service.order.infrastructure.catalog.rest;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeoutException;

import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.stereotype.Component;

import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.github.resilience4j.timelimiter.annotation.TimeLimiter;

import com.vromero.portfolio.order_service.order.application.place.CatalogProducts;
import com.vromero.portfolio.order_service.order.application.place.ProductCatalog;
import com.vromero.portfolio.order_service.order.application.place.ProductCatalogUnavailableException;
import com.vromero.portfolio.order_service.order.domain.line.ProductId;

/**
 * Adapter of the {@link ProductCatalog} port over the REST API of catalog-service: the search of the
 * products that can be bought, {@code GET /api/v1/available-products}, filtered by their ids. How the
 * communication is done, and what its failures mean, belongs to {@link CatalogServiceClient}.
 * <p>
 * How long to wait, when to stop calling and what to do instead depend on what the answer is used for, so
 * each operation declares its own resilience patterns, configured in {@code application.yaml} under its name.
 * <p>
 * The request is sent in a task of Spring Boot, which keeps the access token and the trace of the caller.
 */
@Component
class RestProductCatalog implements ProductCatalog {

	private static final String AVAILABLE_PRODUCTS = "/api/v1/available-products";

	/** The name of the operation in the configuration and the metrics of its resilience patterns. */
	private static final String FIND_AVAILABLE = "find-available-products";

	private final CatalogServiceClient catalogService;
	private final AsyncTaskExecutor executor;

	RestProductCatalog(CatalogServiceClient catalogService, AsyncTaskExecutor applicationTaskExecutor) {
		this.catalogService = catalogService;
		this.executor = applicationTaskExecutor;
	}

	/**
	 * From the outer pattern to the inner one: each try has its own time limit and counts in the circuit
	 * breaker, and the fallback applies once there are no more tries.
	 */
	@Override
	@Retry(name = FIND_AVAILABLE, fallbackMethod = "unavailable")
	@CircuitBreaker(name = FIND_AVAILABLE)
	@TimeLimiter(name = FIND_AVAILABLE)
	public CompletableFuture<CatalogProducts> findAvailable(Set<ProductId> ids) {
		// Without a filter by id, the catalog would answer any product.
		if (ids.isEmpty()) {
			return CompletableFuture.completedFuture(new CatalogProducts(List.of()));
		}
		return executor.submitCompletable(() -> request(ids).toCatalogProducts());
	}

	/** The catalog did not answer in time. An order needs its current prices, so there is nothing to use instead. */
	private CompletableFuture<CatalogProducts> unavailable(Set<ProductId> ids, TimeoutException timeout) {
		return CompletableFuture.failedFuture(new ProductCatalogUnavailableException(timeout));
	}

	/** The catalog is not called, because it has been failing. */
	private CompletableFuture<CatalogProducts> unavailable(Set<ProductId> ids, CallNotPermittedException circuitOpen) {
		return CompletableFuture.failedFuture(new ProductCatalogUnavailableException(circuitOpen));
	}

	private AvailableProductsResponse request(Set<ProductId> ids) {
		// The path is given apart from the query, so that the metrics of the client are tagged with it and
		// not with the ids. The page has room for every product.
		return catalogService.call(client -> client.get()
				.uri(AVAILABLE_PRODUCTS, uri -> uri
						.queryParam("id[in]", ids.stream().map(ProductId::value).toList())
						.queryParam("size", ids.size())
						.build())
				.retrieve()
				.body(AvailableProductsResponse.class));
	}

}
