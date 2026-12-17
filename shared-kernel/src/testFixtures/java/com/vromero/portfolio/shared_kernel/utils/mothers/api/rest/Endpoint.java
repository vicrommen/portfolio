package com.vromero.portfolio.shared_kernel.utils.mothers.api.rest;

import java.util.UUID;

import org.springframework.http.HttpMethod;

/**
 * An endpoint of a REST API: its method and the pattern of its path (such as
 * {@code /api/v1/orders/{id}}). Two endpoints are equal when both are, so the same path can be public
 * with one method and protected with another.
 */
public record Endpoint(HttpMethod method, String path) {

	/** The value of every variable of the paths: a version 4 UUID, as identifiers are. */
	private static final String VARIABLE = UUID.randomUUID().toString();

	/** The path to request, with every variable filled with the same random UUID. */
	public String uri() {
		return path.replaceAll("\\{[^}]+}", VARIABLE);
	}

	@Override
	public String toString() {
		return method + " " + path;
	}

}
