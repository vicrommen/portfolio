package com.vromero.portfolio.shared_kernel.domain;

import static com.vromero.portfolio.shared_kernel.utils.assertions.VersionAssertions.assertCreatedFrom;
import static com.vromero.portfolio.shared_kernel.utils.assertions.VersionAssertions.assertEquals;
import static com.vromero.portfolio.shared_kernel.utils.assertions.VersionAssertions.assertIsInitial;
import static com.vromero.portfolio.shared_kernel.utils.assertions.VersionAssertions.assertIsNotInitial;
import static com.vromero.portfolio.shared_kernel.utils.assertions.VersionAssertions.assertRejectedAsNegative;
import static com.vromero.portfolio.shared_kernel.utils.assertions.VersionAssertions.assertRejectedAsNull;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.shared_kernel.utils.mothers.VersionMother;

class VersionTest {

	@Test
	void createsTheInitialVersion() {
		// When the initial version is created
		Version version = Version.initial();

		// Then it is zero and marks an aggregate that has never been stored
		assertIsInitial(version);
	}

	@Test
	void createsFromAStoredValue() {
		// Given the value of a stored version
		long value = VersionMother.storedValue();

		// When a version is created from it
		Version version = Version.of(value);

		// Then it holds that value and is not the initial version
		assertCreatedFrom(value, version);
		assertIsNotInitial(version);
	}

	@Test
	void createsTheInitialVersionFromZero() {
		// When a version is created from zero
		Version version = Version.of(0L);

		// Then it is the initial version
		assertEquals(Version.initial(), version);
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
