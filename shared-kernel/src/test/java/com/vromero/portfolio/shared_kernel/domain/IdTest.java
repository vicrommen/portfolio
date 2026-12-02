package com.vromero.portfolio.shared_kernel.domain;

import static com.vromero.portfolio.shared_kernel.utils.assertions.IdAssertions.assertCreatedFrom;
import static com.vromero.portfolio.shared_kernel.utils.assertions.IdAssertions.assertEquals;
import static com.vromero.portfolio.shared_kernel.utils.assertions.IdAssertions.assertIsVersion4;
import static com.vromero.portfolio.shared_kernel.utils.assertions.IdAssertions.assertNotEquals;
import static com.vromero.portfolio.shared_kernel.utils.assertions.IdAssertions.assertRejectedAsMalformed;
import static com.vromero.portfolio.shared_kernel.utils.assertions.IdAssertions.assertRejectedAsNotVersion4;
import static com.vromero.portfolio.shared_kernel.utils.assertions.IdAssertions.assertRejectedAsNull;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.shared_kernel.utils.mothers.IdMother;

/**
 * Tests the behaviour every identifier inherits from {@link Id}, through two minimal subclasses.
 */
class IdTest {

	@Test
	void generatesVersion4Id() {
		assertIsVersion4(FirstId.generate());
	}

	@Test
	void generatesDifferentIds() {
		assertNotEquals(FirstId.generate(), FirstId.generate());
	}

	@Test
	void createsFromUuid() {
		UUID value = IdMother.validValue();

		assertCreatedFrom(value, new FirstId(value));
	}

	@Test
	void createsFromString() {
		String value = IdMother.validValueAsString();

		assertCreatedFrom(value, new FirstId(value));
	}

	@Test
	void isEqualWhenTypeAndValueAreEqual() {
		UUID value = IdMother.validValue();

		assertEquals(new FirstId(value), new FirstId(value));
	}

	@Test
	void isNotEqualToAnotherIdTypeWithTheSameValue() {
		UUID value = IdMother.validValue();

		assertNotEquals(new FirstId(value), new SecondId(value));
	}

	@Test
	void rejectsNullUuid() {
		assertRejectedAsNull(FirstId.class, () -> new FirstId((UUID) null));
	}

	@Test
	void rejectsNullString() {
		assertRejectedAsNull(FirstId.class, () -> new FirstId((String) null));
	}

	@Test
	void rejectsMalformedString() {
		String value = IdMother.malformedValue();

		assertRejectedAsMalformed(FirstId.class, value, () -> new FirstId(value));
	}

	@Test
	void rejectsUuidOfAnotherVersion() {
		UUID value = IdMother.nonVersion4Value();

		assertRejectedAsNotVersion4(FirstId.class, value, () -> new FirstId(value));
	}

	private static final class FirstId extends Id {

		FirstId(UUID value) {
			super(value);
		}

		FirstId(String value) {
			super(value);
		}

		static FirstId generate() {
			return new FirstId(newValue());
		}

	}

	private static final class SecondId extends Id {

		SecondId(UUID value) {
			super(value);
		}

	}

}
