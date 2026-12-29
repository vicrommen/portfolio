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

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.MappingBuilder;
import com.github.tomakehurst.wiremock.client.ResponseDefinitionBuilder;
import com.github.tomakehurst.wiremock.http.Fault;
import com.github.tomakehurst.wiremock.stubbing.Scenario;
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
		answer(products(products));
	}

	/** It answers the products of the lines, with the names and prices they have in them. */
	public void answerProductsOf(OrderLines lines) {
		answer(products(lines));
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

	/** It answers the products of the lines, but only starts to after the given time. */
	public void answerLate(OrderLines lines, Duration delay) {
		answer(products(lines).withFixedDelay((int) delay.toMillis()));
	}

	/** It answers the products of the lines, starting at once, but in pieces that take the given time. */
	public void answerSlowly(OrderLines lines, Duration duration) {
		answer(products(lines).withChunkedDribbleDelay(10, (int) duration.toMillis()));
	}

	/** It answers the given status to the first request, and the products of the lines to the next ones. */
	public void failOnceWith(int status, OrderLines lines) {
		answerOnce(aResponse().withStatus(status), products(lines));
	}

	/** It answers the products of the lines: late to the first request, and at once to the next ones. */
	public void answerLateOnce(OrderLines lines, Duration delay) {
		answerOnce(products(lines).withFixedDelay((int) delay.toMillis()), products(lines));
	}

	/** Forgets the answer and the requests. */
	public void reset() {
		server.resetAll();
	}

	/** The requests received since the last {@link #reset}. */
	public List<LoggedRequest> requests() {
		return server.findAll(anyRequestedFor(anyUrl()));
	}

	private static ResponseDefinitionBuilder products(OrderLines lines) {
		return products(lines.value().stream().map(CatalogProductMother::from).toArray(CatalogProduct[]::new));
	}

	private static ResponseDefinitionBuilder products(CatalogProduct... products) {
		return okForJson(Map.of(
				"items", Stream.of(products).map(CatalogServer::json).toList(),
				"page", 0,
				"size", Math.max(products.length, 1),
				"totalItems", products.length,
				"totalPages", 1));
	}

	private void answer(ResponseDefinitionBuilder response) {
		server.stubFor(availableProducts().willReturn(response));
	}

	private void answerOnce(ResponseDefinitionBuilder first, ResponseDefinitionBuilder next) {
		answer(next);
		// The last stub wins, but only in the initial state of the scenario, which its answer leaves.
		server.stubFor(availableProducts().inScenario("once")
				.whenScenarioStateIs(Scenario.STARTED)
				.willSetStateTo("answered")
				.willReturn(first));
	}

	private static MappingBuilder availableProducts() {
		return get(urlPathEqualTo(AVAILABLE_PRODUCTS)).withHeader("Authorization", matching("Bearer .+"));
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
