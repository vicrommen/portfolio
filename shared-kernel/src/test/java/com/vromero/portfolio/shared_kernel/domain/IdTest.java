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
		// When an identifier is generated
		FirstId id = FirstId.generate();

		// Then its value is a version 4 UUID
		assertIsVersion4(id);
	}

	@Test
	void generatesDifferentIds() {
		// When two identifiers are generated
		FirstId first = FirstId.generate();
		FirstId second = FirstId.generate();

		// Then they are not equal
		assertNotEquals(first, second);
	}

	@Test
	void createsFromUuid() {
		// Given a valid UUID
		UUID value = IdMother.validValue();

		// When an identifier is created from it
		FirstId id = new FirstId(value);

		// Then it holds that value
		assertCreatedFrom(value, id);
	}

	@Test
	void createsFromString() {
		// Given a string with a valid UUID
		String value = IdMother.validValueAsString();

		// When an identifier is created from it
		FirstId id = new FirstId(value);

		// Then it holds that value
		assertCreatedFrom(value, id);
	}

	@Test
	void isEqualWhenTypeAndValueAreEqual() {
		// Given a valid UUID
		UUID value = IdMother.validValue();

		// When two identifiers of the same type are created from it
		FirstId first = new FirstId(value);
		FirstId second = new FirstId(value);

		// Then both are equal
		assertEquals(first, second);
	}

	@Test
	void isNotEqualToAnotherIdTypeWithTheSameValue() {
		// Given a valid UUID
		UUID value = IdMother.validValue();

		// When two identifiers of different types are created from it
		FirstId first = new FirstId(value);
		SecondId second = new SecondId(value);

		// Then they are not equal
		assertNotEquals(first, second);
	}

	@Test
	void rejectsNullUuid() {
		// When an identifier is created from a null UUID
		// Then it is rejected as null
		assertRejectedAsNull(FirstId.class, () -> new FirstId((UUID) null));
	}

	@Test
	void rejectsNullString() {
		// When an identifier is created from a null string
		// Then it is rejected as null
		assertRejectedAsNull(FirstId.class, () -> new FirstId((String) null));
	}

	@Test
	void rejectsMalformedString() {
		// Given a string with an invalid UUID format
		String value = IdMother.malformedValue();

		// When an identifier is created from it
		// Then it is rejected as malformed
		assertRejectedAsMalformed(FirstId.class, value, () -> new FirstId(value));
	}

	@Test
	void rejectsUuidOfAnotherVersion() {
		// Given a UUID that is not version 4
		UUID value = IdMother.nonVersion4Value();

		// When an identifier is created from it
		// Then it is rejected because of its version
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
