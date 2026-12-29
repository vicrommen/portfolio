package com.vromero.portfolio.order_service.order.infrastructure.catalog.rest;

import java.io.IOException;
import java.util.function.Function;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.vromero.portfolio.order_service.order.application.place.ProductCatalogUnavailableException;

/**
 * How this service communicates with catalog-service, whatever it asks for: where it is, what every request
 * carries and what its failures mean. The adapters that call it only know their own request and answer.
 * <p>
 * Every request carries the access token of the user ({@link AccessTokenForwardingInterceptor}) and the
 * trace of the request being served, which the {@link RestClient.Builder} of Spring Boot propagates.
 * <p>
 * Only a failure that may be gone later is reported as the catalog being unavailable: no connection, a
 * connection cut, or a {@code 5xx}. Any other one (a {@code 4xx}, or an answer that cannot be read) means
 * that both services do not understand each other. It is a bug, so it is let through as an unexpected error.
 */
@Component
class CatalogServiceClient {

	private final RestClient restClient;

	/** @param url the address of catalog-service, which each environment sets */
	CatalogServiceClient(RestClient.Builder builder, @Value("${catalog-service.url}") String url) {
		this.restClient = builder.baseUrl(url).requestInterceptor(new AccessTokenForwardingInterceptor()).build();
	}

	/**
	 * Runs a request and returns its answer. The request must read its answer before it returns, so that a
	 * failure halfway it is handled too.
	 *
	 * @throws ProductCatalogUnavailableException if catalog-service cannot answer now
	 */
	<T> T call(Function<RestClient, T> request) {
		try {
			return request.apply(restClient);
		}
		catch (RestClientException exception) {
			if (isTemporary(exception)) {
				throw new ProductCatalogUnavailableException(exception);
			}
			throw exception;
		}
	}

	/** Whether catalog-service failed ({@code 5xx}) or the communication with it did, also halfway its answer. */
	private static boolean isTemporary(RestClientException exception) {
		if (exception instanceof HttpServerErrorException) {
			return true;
		}
		for (Throwable cause = exception.getCause(); cause != null; cause = cause.getCause()) {
			if (cause instanceof IOException) {
				return true;
			}
		}
		return false;
	}

}
