package com.vromero.portfolio.shared_kernel.utils.mothers.api.rest;

import org.springframework.mock.web.MockHttpServletRequest;

/** Creates requests of a REST API for the unit tests of its exception handlers. */
public final class HttpServletRequestMother {

	/** Path of every request: the instance of the problems that answer it. */
	public static final String PATH = "/api/v1/samples";

	private HttpServletRequestMother() {
	}

	/** A {@code GET} of {@link #PATH}. */
	public static MockHttpServletRequest get() {
		return new MockHttpServletRequest("GET", PATH);
	}

}
