package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;

import com.vromero.portfolio.shared_kernel.domain.aggregate.Version;

class ETagsTest {

	@Test
	void isTheVersionAsAStrongEntityTag() {
		// When the ETag of a version is built
		String eTag = ETags.of(Version.of(3L));

		// Then it is the version between quotes
		assertThat(eTag).isEqualTo("\"3\"");
	}

	@Test
	void rejectsAMissingVersion() {
		// When the ETag of an aggregate that was never stored is built
		// Then it is rejected as a programming error
		assertThatThrownBy(() -> ETags.of(null)).isInstanceOf(NullPointerException.class);
	}

	@Test
	void readsTheVersionOfAnIfMatchHeader() {
		// When an If-Match header with the ETag of a version is read
		Long version = ETags.versionFromIfMatch("\"3\"");

		// Then it is that version
		assertThat(version).isEqualTo(3L);
	}

	@Test
	void readsTheVersionOfTheETagItBuilds() {
		// Given the ETag of a version, as sent back by a client
		String eTag = ETags.of(Version.of(42L));

		// When it is read as an If-Match header
		Long version = ETags.versionFromIfMatch(eTag);

		// Then it is the same version
		assertThat(version).isEqualTo(42L);
	}

	@Test
	void ignoresSurroundingWhitespace() {
		// When an If-Match header with surrounding whitespace is read
		Long version = ETags.versionFromIfMatch(" \"3\" ");

		// Then it is read as without it
		assertThat(version).isEqualTo(3L);
	}

	@Test
	void requiresTheIfMatchHeader() {
		// When a missing If-Match header is read
		IfMatchRequiredException exception = catchThrowableOfType(IfMatchRequiredException.class,
				() -> ETags.versionFromIfMatch(null));

		// Then it is required, naming the header
		assertThat(exception.status()).isEqualTo(HttpStatus.PRECONDITION_REQUIRED);
		assertThat(exception.code()).isEqualTo(IfMatchRequiredException.CODE);
		assertThat(exception.field()).isEqualTo("If-Match");
		assertThat(exception).hasMessage("If-Match is required: send the ETag of the resource as you read it");
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "3", "W/\"3\"", "*", "\"3\", \"4\"", "\"-1\"", "\"three\"", "\"1234567890123456789\"" })
	void rejectsAnIfMatchHeaderThatIsNotTheETagOfAVersion(String header) {
		// When an If-Match header that is not a single strong ETag of a version is read
		InvalidIfMatchException exception = catchThrowableOfType(InvalidIfMatchException.class,
				() -> ETags.versionFromIfMatch(header));

		// Then it is rejected as a bad request, naming the header
		assertThat(exception.status()).isEqualTo(HttpStatus.BAD_REQUEST);
		assertThat(exception.code()).isEqualTo(InvalidIfMatchException.CODE);
		assertThat(exception.field()).isEqualTo("If-Match");
		assertThat(exception).hasMessage("If-Match must be a single ETag such as \"3\", but was " + header);
	}

}
