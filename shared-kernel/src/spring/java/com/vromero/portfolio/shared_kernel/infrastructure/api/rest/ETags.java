package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.vromero.portfolio.shared_kernel.domain.aggregate.Version;

/**
 * Converts the version of an aggregate into the ETag of its resource and back (ADR-0048). The ETag
 * is the version as a strong entity tag: version {@code 3} is {@code "3"}, quotes included.
 */
public final class ETags {

	/** One strong entity tag whose value is a version. At most 18 digits, so that it fits a long. */
	private static final Pattern VERSION_TAG = Pattern.compile("\"(\\d{1,18})\"");

	private ETags() {
	}

	/**
	 * The ETag of the given version.
	 *
	 * @throws NullPointerException if there is no version: responses are built from stored
	 * aggregates, which always have one
	 */
	public static String of(Version version) {
		Objects.requireNonNull(version, "version must not be null: only stored aggregates have an ETag");
		return "\"" + version.value() + "\"";
	}

	/**
	 * The version the client read, from the {@code If-Match} header of a request that changes a
	 * resource. It is passed to the application service, which bases the change on it.
	 *
	 * @param header the value of the {@code If-Match} header, or {@code null} if it was not sent
	 * @throws IfMatchRequiredException if the header was not sent
	 * @throws InvalidIfMatchException if the header is not a single strong ETag of a version (for
	 * example, a weak ETag, {@code *} or a list)
	 */
	public static Long versionFromIfMatch(String header) {
		if (header == null) {
			throw new IfMatchRequiredException();
		}
		Matcher matcher = VERSION_TAG.matcher(header.strip());
		if (!matcher.matches()) {
			throw new InvalidIfMatchException(header);
		}
		return Long.valueOf(matcher.group(1));
	}

}
