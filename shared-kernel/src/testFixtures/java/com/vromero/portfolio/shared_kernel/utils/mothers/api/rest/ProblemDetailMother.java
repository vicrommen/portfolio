package com.vromero.portfolio.shared_kernel.utils.mothers.api.rest;

import java.net.URI;
import java.util.UUID;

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

	/**
	 * A part of the request that cannot be read as what it must be, such as a query parameter with a
	 * wrong syntax or a number that is not a number, named as the client sent it.
	 */
	public static ProblemDetail invalidFormat(String field, String instance) {
		return ofField(HttpStatus.BAD_REQUEST, "request.invalid-format", field, field + " has an invalid format",
				instance);
	}

	/** A value of the request that is a UUID, but not of version 4, as identifiers are (ADR-0018). */
	public static ProblemDetail notVersion4Uuid(String field, UUID value, String instance) {
		return ofField(HttpStatus.BAD_REQUEST, "value.invalid-uuid", field,
				field + " must be a version 4 UUID, but was version " + value.version() + ": " + value, instance);
	}

	/** A value of the request rejected by a rule of the domain, named as the client sent it. */
	public static ProblemDetail invalidValue(String code, String field, String detail, String instance) {
		return ofField(HttpStatus.BAD_REQUEST, code, field, detail, instance);
	}

	/** A request sent without an access token. */
	public static ProblemDetail authenticationRequired(String instance) {
		return of(HttpStatus.UNAUTHORIZED, "authentication.required",
				"An access token is required: send it in the Authorization header as Bearer <token>", instance);
	}

	/**
	 * A request sent with an access token that is not valid, for any reason: the reason is not told to
	 * the client.
	 */
	public static ProblemDetail invalidAccessToken(String instance) {
		return of(HttpStatus.UNAUTHORIZED, "authentication.invalid-token",
				"The access token is not valid: request a new one", instance);
	}

	/** A change of a resource sent without {@code If-Match} (ADR-0048). */
	public static ProblemDetail ifMatchRequired(String instance) {
		return ofField(HttpStatus.PRECONDITION_REQUIRED, "if-match.required", "If-Match",
				"If-Match is required: send the ETag of the resource as you read it", instance);
	}

	/** A change of a resource sent with an {@code If-Match} that is not a single strong ETag (ADR-0048). */
	public static ProblemDetail invalidIfMatch(String header, String instance) {
		return ofField(HttpStatus.BAD_REQUEST, "if-match.invalid", "If-Match",
				"If-Match must be a single ETag such as \"3\", but was " + header, instance);
	}

	/** A change of a resource based on a version that is not the stored one (ADR-0036). */
	public static ProblemDetail versionConflict(String instance) {
		return of(HttpStatus.PRECONDITION_FAILED, "resource.version-conflict",
				"The resource was changed by another request: read it again and retry", instance);
	}

	/** An operation sent without {@code Idempotency-Key} to an endpoint that needs it. */
	public static ProblemDetail idempotencyKeyRequired(String instance) {
		return ofField(HttpStatus.BAD_REQUEST, "idempotency-key.required", "Idempotency-Key",
				"Idempotency-Key is required: send a new UUID for each operation, and the same one to retry it",
				instance);
	}

	/** An operation sent with an {@code Idempotency-Key} that is not a UUID. */
	public static ProblemDetail invalidIdempotencyKey(String header, String instance) {
		return ofField(HttpStatus.BAD_REQUEST, "idempotency-key.invalid", "Idempotency-Key",
				"Idempotency-Key must be a UUID, but was " + header, instance);
	}

	/** A request whose transaction exceeded its time limit, so it was rolled back. */
	public static ProblemDetail timeout(String instance) {
		return of(HttpStatus.SERVICE_UNAVAILABLE, "server.timeout",
				"The request took too long and changed nothing: retry it", instance);
	}

}
