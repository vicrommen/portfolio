package com.vromero.portfolio.shared_kernel.domain;

import static com.vromero.portfolio.shared_kernel.utils.assertions.VersionAssertions.assertRejectedAsConflict;

import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.shared_kernel.utils.mothers.IdMother;

class VersionConflictExceptionTest {

	@Test
	void namesTheAggregateByItsId() {
		// Given the id of an aggregate
		SampleId id = new SampleId(IdMother.validValue());

		// When a version conflict is raised for it
		// Then it carries the id and its code, and names the aggregate by the public name of its id
		assertRejectedAsConflict(id, () -> {
			throw new VersionConflictException(id);
		});
	}

	@ValueObjectName("sampleId")
	private static final class SampleId extends Id {

		SampleId(UUID value) {
			super(value);
		}

	}

}
