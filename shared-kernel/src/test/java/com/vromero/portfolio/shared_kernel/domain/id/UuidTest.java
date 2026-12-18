package com.vromero.portfolio.shared_kernel.domain.id;

import static com.vromero.portfolio.shared_kernel.utils.assertions.IdAssertions.assertRejectedAsNotVersion4;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.shared_kernel.domain.ValueUtils;
import com.vromero.portfolio.shared_kernel.utils.mothers.IdMother;

class UuidTest {

	@Test
	void generatesVersion4Uuids() {
		// When two UUIDs are generated
		UUID first = Uuid.generate();
		UUID second = Uuid.generate();

		// Then both are version 4, and different
		assertThat(first.version()).isEqualTo(4);
		assertThat(second.version()).isEqualTo(4);
		assertThat(first).isNotEqualTo(second);
	}

	@Test
	void acceptsAVersion4Uuid() {
		// Given a version 4 UUID
		UUID value = IdMother.validValue();

		// When it is required to be version 4
		// Then it is accepted
		assertThatNoException().isThrownBy(() -> Uuid.requireVersion4(ValueUtils.of("sampleId", value)));
	}

	@Test
	void rejectsAUuidOfAnotherVersion() {
		// Given a UUID that is not version 4
		UUID value = IdMother.nonVersion4Value();

		// When it is required to be version 4
		// Then it is rejected, named after the value
		assertRejectedAsNotVersion4("sampleId", value, () -> Uuid.requireVersion4(ValueUtils.of("sampleId", value)));
	}

}
