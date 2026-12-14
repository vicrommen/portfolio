package com.vromero.portfolio.shared_kernel.utils.assertions.api.rest;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;

/**
 * Reusable assertions for the {@code Location} header of a REST response.
 */
public final class LocationAssertions {

	private LocationAssertions() {
	}

	/** The location points to the resource at the given path. */
	public static void assertPointsTo(String expectedPath, URI actual) {
		assertThat(actual).isNotNull();
		assertThat(actual.getPath()).isEqualTo(expectedPath);
	}

}
