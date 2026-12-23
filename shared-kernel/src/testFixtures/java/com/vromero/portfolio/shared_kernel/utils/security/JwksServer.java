package com.vromero.portfolio.shared_kernel.utils.security;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import com.sun.net.httpserver.HttpServer;
import com.vromero.portfolio.shared_kernel.utils.mothers.security.AccessTokenMother;

/**
 * Serves over HTTP the public keys of the tokens of {@link AccessTokenMother} (JWKS), in place of
 * Keycloak: the identity provider is another service, so the end-to-end tests mock it (ADR-0051). The
 * service downloads the keys from {@link #jwkSetUri()} and validates real signed tokens, as in
 * production.
 */
public final class JwksServer {

	private static final String PATH = "/protocol/openid-connect/certs";

	private final HttpServer server;

	private JwksServer(HttpServer server) {
		this.server = server;
	}

	/** Starts the server on a free port of the loopback address. */
	public static JwksServer start() {
		try {
			HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
			byte[] body = AccessTokenMother.jwkSet().getBytes(StandardCharsets.UTF_8);
			server.createContext(PATH, exchange -> {
				exchange.getResponseHeaders().add("Content-Type", "application/json");
				exchange.sendResponseHeaders(200, body.length);
				try (OutputStream response = exchange.getResponseBody()) {
					response.write(body);
				}
			});
			server.start();
			return new JwksServer(server);
		} catch (IOException e) {
			throw new UncheckedIOException("The JWKS server of the tests could not be started", e);
		}
	}

	/** Address of the public keys, for the {@code jwk-set-uri} of the service. */
	public String jwkSetUri() {
		return "http://" + server.getAddress().getHostString() + ":" + server.getAddress().getPort() + PATH;
	}

}
