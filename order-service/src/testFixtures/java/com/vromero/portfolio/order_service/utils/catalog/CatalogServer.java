package com.vromero.portfolio.order_service.utils.catalog;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import com.vromero.portfolio.order_service.order.application.place.CatalogProduct;
import com.vromero.portfolio.order_service.order.domain.line.OrderLines;
import com.vromero.portfolio.order_service.utils.mothers.order.place.CatalogProductMother;

/**
 * Serves over HTTP the available products, in place of catalog-service: it is another service, so the
 * tests mock it (ADR-0051). The service calls it with its real client, as in production.
 * <p>
 * It answers as catalog-service does {@code GET /api/v1/available-products}: the products added with
 * {@link #add} whose id is in the filter {@code id[in]}, with the members that this service does not read
 * too, or a {@code 401} without an access token. It can also be told to fail. It keeps the requests it
 * receives. {@link #reset} forgets everything, so that a test does not see what another one left.
 */
public final class CatalogServer {

	private static final String AVAILABLE_PRODUCTS = "/api/v1/available-products";

	private final HttpServer server;
	private final Map<String, CatalogProduct> products = new ConcurrentHashMap<>();
	private final List<Request> requests = new CopyOnWriteArrayList<>();
	private volatile Answer answer = this::answerProducts;

	/** A request that the server received. A header that was not sent is {@code null}. */
	public record Request(String method, String path, Map<String, List<String>> parameters, String authorization,
			String traceParent) {
	}

	@FunctionalInterface
	private interface Answer {

		void to(HttpExchange exchange, Request request) throws IOException;

	}

	private CatalogServer(HttpServer server) {
		this.server = server;
	}

	/** Starts the server on a free port of the loopback address. */
	public static CatalogServer start() {
		try {
			HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
			CatalogServer catalog = new CatalogServer(server);
			server.createContext("/", catalog::handle);
			server.start();
			return catalog;
		} catch (IOException e) {
			throw new UncheckedIOException("The catalog server of the tests could not be started", e);
		}
	}

	/** Address of the catalog, for the {@code catalog-service.url} of the service. */
	public String url() {
		return "http://" + server.getAddress().getHostString() + ":" + server.getAddress().getPort();
	}

	/** Makes the products available. */
	public void add(CatalogProduct... available) {
		Stream.of(available).forEach(product -> products.put(product.id().toString(), product));
	}

	/** Makes the products of the lines available, with the names and prices they have in them. */
	public void add(OrderLines lines) {
		lines.value().forEach(line -> add(CatalogProductMother.from(line)));
	}

	/** From now on, every request is answered with the given status and no body. */
	public void failWith(int status) {
		answer = (exchange, request) -> exchange.sendResponseHeaders(status, -1);
	}

	/** From now on, every request is answered with {@code 200} and the given body. */
	public void answerWith(String body) {
		answer = (exchange, request) -> send(exchange, body);
	}

	/** From now on, the connection of every request is closed halfway its answer. */
	public void cutTheAnswers() {
		answer = (exchange, request) -> {
			exchange.getResponseHeaders().add("Content-Type", "application/json");
			exchange.sendResponseHeaders(200, 1000);
			exchange.getResponseBody().write("{\"items\":[".getBytes(StandardCharsets.UTF_8));
			exchange.getResponseBody().flush();
		};
	}

	/** Forgets the products, the requests and the failures. */
	public void reset() {
		products.clear();
		requests.clear();
		answer = this::answerProducts;
	}

	/** The requests received since the last {@link #reset}, in their order. */
	public List<Request> requests() {
		return List.copyOf(requests);
	}

	private void handle(HttpExchange exchange) throws IOException {
		try (exchange) {
			Request request = new Request(exchange.getRequestMethod(), exchange.getRequestURI().getPath(),
					parameters(exchange.getRequestURI().getRawQuery()),
					exchange.getRequestHeaders().getFirst("Authorization"),
					exchange.getRequestHeaders().getFirst("traceparent"));
			requests.add(request);
			answer.to(exchange, request);
		}
	}

	private void answerProducts(HttpExchange exchange, Request request) throws IOException {
		if (request.authorization() == null || !request.authorization().startsWith("Bearer ")) {
			exchange.sendResponseHeaders(401, -1);
			return;
		}
		if (!request.method().equals("GET") || !request.path().equals(AVAILABLE_PRODUCTS)) {
			exchange.sendResponseHeaders(404, -1);
			return;
		}
		List<CatalogProduct> found = request.parameters().getOrDefault("id[in]", List.of()).stream()
				.map(products::get).filter(Objects::nonNull).toList();
		send(exchange, """
				{"items": [%s], "page": 0, "size": %s, "totalItems": %d, "totalPages": 1}
				""".formatted(found.stream().map(CatalogServer::json).collect(Collectors.joining(", ")),
				request.parameters().getOrDefault("size", List.of("20")).getFirst(), found.size()));
	}

	private static String json(CatalogProduct product) {
		return """
				{"id": "%s", "name": "%s", "description": "Not read by this service",
				 "price": {"amount": "%s", "currency": "%s"}}
				""".formatted(product.id(), product.name().value(), product.price().amount().toPlainString(),
				product.price().currency().getCurrencyCode());
	}

	private static void send(HttpExchange exchange, String json) throws IOException {
		byte[] body = json.getBytes(StandardCharsets.UTF_8);
		exchange.getResponseHeaders().add("Content-Type", "application/json");
		exchange.sendResponseHeaders(200, body.length);
		exchange.getResponseBody().write(body);
	}

	private static Map<String, List<String>> parameters(String query) {
		if (query == null) {
			return Map.of();
		}
		return Stream.of(query.split("&"))
				.map(parameter -> parameter.split("=", 2))
				.collect(Collectors.groupingBy(parameter -> decode(parameter[0]),
						Collectors.mapping(parameter -> decode(parameter[1]), Collectors.toList())));
	}

	private static String decode(String text) {
		return URLDecoder.decode(text, StandardCharsets.UTF_8);
	}

}
