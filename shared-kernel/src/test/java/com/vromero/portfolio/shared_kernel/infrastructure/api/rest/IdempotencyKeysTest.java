package com.vromero.portfolio.shared_kernel.infrastructure.api.rest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;

class IdempotencyKeysTest {

	private static final String KEY = "3f2a9c1b-7d4e-4a6b-9c8d-1e2f3a4b5c6d";

	@ParameterizedTest
	@ValueSource(strings = { KEY, "3F2A9C1B-7D4E-4A6B-9C8D-1E2F3A4B5C6D", " " + KEY + " " })
	void readsTheKeyOfTheHeader(String header) {
		// When an Idempotency-Key header with a UUID is read, in any case and with surrounding whitespace
		UUID key = IdempotencyKeys.fromHeader(header);

		// Then it is that UUID
		assertThat(key).isEqualTo(UUID.fromString(KEY));
	}

	@Test
	void requiresTheHeader() {
		// When a missing Idempotency-Key header is read
		IdempotencyKeyRequiredException exception = catchThrowableOfType(IdempotencyKeyRequiredException.class,
				() -> IdempotencyKeys.fromHeader(null));

		// Then it is required, naming the header
		assertThat(exception.status()).isEqualTo(HttpStatus.BAD_REQUEST);
		assertThat(exception.code()).isEqualTo("idempotency-key.required");
		assertThat(exception.field()).isEqualTo("Idempotency-Key");
		assertThat(exception).hasMessage("Idempotency-Key is required: send a new UUID for each operation, "
				+ "and the same one to retry it");
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "   ", "order-42", "\"" + KEY + "\"", KEY + ", " + KEY })
	void rejectsAHeaderThatIsNotAUuid(String header) {
		// When an Idempotency-Key header that is not a single UUID is read
		InvalidIdempotencyKeyException exception = catchThrowableOfType(InvalidIdempotencyKeyException.class,
				() -> IdempotencyKeys.fromHeader(header));

		// Then it is rejected as a bad request, naming the header
		assertThat(exception.status()).isEqualTo(HttpStatus.BAD_REQUEST);
		assertThat(exception.code()).isEqualTo("idempotency-key.invalid");
		assertThat(exception.field()).isEqualTo("Idempotency-Key");
		assertThat(exception).hasMessage("Idempotency-Key must be a UUID, but was " + header);
	}

}
