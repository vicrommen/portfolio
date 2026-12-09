package com.vromero.portfolio.shared_kernel.domain.aggregate;

import static com.vromero.portfolio.shared_kernel.utils.assertions.VersionAssertions.assertCreatedFrom;
import static com.vromero.portfolio.shared_kernel.utils.assertions.VersionAssertions.assertRejectedAsNegative;
import static com.vromero.portfolio.shared_kernel.utils.assertions.VersionAssertions.assertRejectedAsNull;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.shared_kernel.utils.mothers.VersionMother;

class VersionTest {

	@Test
	void createsFromAStoredValue() {
		// Given the value of a stored version
		long value = VersionMother.storedValue();

		// When a version is created from it
		Version version = Version.of(value);

		// Then it holds that value
		assertCreatedFrom(value, version);
	}

	@Test
	void acceptsZero() {
		// When a version is created from zero
		Version version = Version.of(0L);

		// Then it holds zero
		assertCreatedFrom(0, version);
	}

	@Test
	void rejectsNull() {
		// When a version is created from null
		// Then it is rejected as null
		assertRejectedAsNull(() -> Version.of(null));
	}

	@Test
	void rejectsANegativeValue() {
		// Given a negative value
		long value = VersionMother.negativeValue();

		// When a version is created from it
		// Then it is rejected as negative
		assertRejectedAsNegative(value, () -> Version.of(value));
	}

}
