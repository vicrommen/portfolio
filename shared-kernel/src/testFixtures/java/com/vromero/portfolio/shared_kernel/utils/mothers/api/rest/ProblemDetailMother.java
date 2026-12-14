package com.vromero.portfolio.shared_kernel.utils.mothers.api.rest;

import java.net.URI;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

/**
 * Creates the error responses that a REST API is expected to answer (ADR-0046), to compare them with
 * the received ones. They have no error id: it is different on every response.
 */
public final class ProblemDetailMother {

	private static final String CODE = "code";
	private static final String FIELD = "field";

	private ProblemDetailMother() {
	}

	/** A problem that names no field. */
	public static ProblemDetail of(HttpStatus status, String code, String detail, String instance) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setTitle(status.getReasonPhrase());
		problem.setInstance(URI.create(instance));
		problem.setProperty(CODE, code);
		return problem;
	}

	/** A problem that names the rejected field. */
	public static ProblemDetail ofField(HttpStatus status, String code, String field, String detail,
			String instance) {
		ProblemDetail problem = of(status, code, detail, instance);
		problem.setProperty(FIELD, field);
		return problem;
	}

}
