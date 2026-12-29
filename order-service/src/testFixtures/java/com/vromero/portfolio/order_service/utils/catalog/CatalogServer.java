package com.vromero.portfolio.order_service.utils.catalog;

import static com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder.okForJson;
import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.anyRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.matching;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.http.Fault;
import com.github.tomakehurst.wiremock.verification.LoggedRequest;

import com.vromero.portfolio.order_service.order.application.place.CatalogProduct;
import com.vromero.portfolio.order_service.order.domain.line.OrderLines;
import com.vromero.portfolio.order_service.utils.mothers.order.place.CatalogProductMother;

/**
 * Takes the place of catalog-service: another service, so the tests mock it, with WireMock (ADR-0123). The
 * service calls it with its real client, as in production.
 * <p>
 * It tells what the catalog answers to {@code GET /api/v1/available-products} with an access token; any
 * other request gets a {@code 404}. The last answer set replaces the previous one. It does not apply the
 * filters of the request: a test sets the products that the catalog would answer, and checks the request
 * in {@link #requests}. {@link #reset} forgets everything, so a test does not see what another one left.
 */
public final class CatalogServer {

	private static final String AVAILABLE_PRODUCTS = "/api/v1/available-products";

	private final WireMockServer server;

	private CatalogServer(WireMockServer server) {
		this.server = server;
	}

	/** Starts the server on a free port of the loopback address. */
	public static CatalogServer start() {
		WireMockServer server = new WireMockServer(wireMockConfig().bindAddress("127.0.0.1").dynamicPort());
		server.start();
		return new CatalogServer(server);
	}

	/** Address of the catalog, for the {@code catalog-service.url} of the service. */
	public String url() {
		return server.baseUrl();
	}

	/** It answers the given products, with the members that this service does not read too. */
	public void answerProducts(CatalogProduct... products) {
		answer(okForJson(Map.of(
				"items", Stream.of(products).map(CatalogServer::json).toList(),
				"page", 0,
				"size", Math.max(products.length, 1),
				"totalItems", products.length,
				"totalPages", 1)));
	}

	/** It answers the products of the lines, with the names and prices they have in them. */
	public void answerProductsOf(OrderLines lines) {
		answerProducts(lines.value().stream().map(CatalogProductMother::from).toArray(CatalogProduct[]::new));
	}

	/** It answers {@code 200} with the given body. */
	public void answerBody(String body) {
		answer(okJson(body));
	}

	/** It answers the given status, without a body. */
	public void failWith(int status) {
		answer(aResponse().withStatus(status));
	}

	/** The connection fails: it is closed without an answer, or halfway it. */
	public void failWith(Fault fault) {
		answer(aResponse().withFault(fault));
	}

	/** Forgets the answer and the requests. */
	public void reset() {
		server.resetAll();
	}

	/** The requests received since the last {@link #reset}. */
	public List<LoggedRequest> requests() {
		return server.findAll(anyRequestedFor(anyUrl()));
	}

	private void answer(ResponseDefinitionBuilder response) {
		server.stubFor(get(urlPathEqualTo(AVAILABLE_PRODUCTS))
				.withHeader("Authorization", matching("Bearer .+"))
				.willReturn(response));
	}

	private static Map<String, Object> json(CatalogProduct product) {
		return Map.of(
				"id", product.id().toString(),
				"name", product.name().value(),
				"description", "Not read by this service",
				"price", Map.of(
						"amount", product.price().amount().toPlainString(),
						"currency", product.price().currency().getCurrencyCode()));
	}

}
