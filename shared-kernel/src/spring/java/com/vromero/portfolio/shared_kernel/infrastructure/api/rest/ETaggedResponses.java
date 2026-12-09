package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import java.net.URI;

import org.springframework.http.ResponseEntity;

import com.vromero.portfolio.shared_kernel.domain.aggregate.Version;

/**
 * Responses that carry a resource and its ETag, built from the version of the aggregate it was
 * assembled from (ADR-0048). Controllers return them instead of setting the header themselves.
 * <p>
 * On a {@code GET} or {@code HEAD} whose {@code If-None-Match} matches the ETag, Spring MVC answers
 * {@code 304 Not Modified} without a body.
 */
public final class ETaggedResponses {

	private ETaggedResponses() {
	}

	/** {@code 200 OK} with the resource and its ETag. */
	public static <T> ResponseEntity<T> ok(Version version, T body) {
		return ResponseEntity.ok().eTag(ETags.of(version)).body(body);
	}

	/** {@code 201 Created} with the new resource, its location and its ETag. */
	public static <T> ResponseEntity<T> created(URI location, Version version, T body) {
		return ResponseEntity.created(location).eTag(ETags.of(version)).body(body);
	}

}
