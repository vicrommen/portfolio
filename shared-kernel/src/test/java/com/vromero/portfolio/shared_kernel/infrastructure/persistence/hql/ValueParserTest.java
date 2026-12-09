package com.vromero.portfolio.shared_kernel.infrastructure.persistence.hql;

import static com.vromero.portfolio.shared_kernel.utils.assertions.IdAssertions.assertRejectedAsNotVersion4;
import static com.vromero.portfolio.shared_kernel.utils.assertions.hql.ValueParserAssertions.assertRejectedAsMalformedInstant;
import static com.vromero.portfolio.shared_kernel.utils.assertions.hql.ValueParserAssertions.assertRejectedAsMalformedUuid;
import static com.vromero.portfolio.shared_kernel.utils.assertions.hql.ValueParserAssertions.assertRejectedAsUnknown;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.criteria.SortDirection;
import com.vromero.portfolio.shared_kernel.domain.id.Id;
import com.vromero.portfolio.shared_kernel.domain.time.InstantValue;
import com.vromero.portfolio.shared_kernel.utils.mothers.IdMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

class ValueParserTest {

	private static final String FIELD = "field";

	@Test
	void bindsTheValueOfTheValueObjectOfAUuid() {
		// Given the text of a valid UUID
		UUID uuid = IdMother.validValue();

		// When it is parsed with an identifier
		Object parameter = ValueParser.uuid(SampleId::new).parse(FIELD, uuid.toString());

		// Then the UUID of the identifier is bound
		assertThat(parameter).isEqualTo(uuid);
	}

	@Test
	void rejectsATextThatIsNotAUuidNamedAfterTheField() {
		// When a text that is not a UUID is parsed
		// Then it is rejected as malformed, named after the field
		assertRejectedAsMalformedUuid(FIELD, "not-a-uuid",
				() -> ValueParser.uuid(SampleId::new).parse(FIELD, "not-a-uuid"));
	}

	@Test
	void rejectsAUuidTheValueObjectDoesNotAcceptNamedAfterTheValueObject() {
		// Given the text of a UUID that is not version 4
		UUID uuid = IdMother.nonVersion4Value();

		// When it is parsed with an identifier
		// Then it is rejected by the identifier, named after it
		assertRejectedAsNotVersion4("sampleId", uuid,
				() -> ValueParser.uuid(SampleId::new).parse(FIELD, uuid.toString()));
	}

	@Test
	void bindsTheValueOfTheValueObjectOfAnInstant() {
		// Given the text of an instant with nanoseconds
		Instant instant = InstantMother.withNanoseconds();

		// When it is parsed with an instant value object
		Object parameter = ValueParser.instant(SampleAt::new).parse(FIELD, instant.toString());

		// Then the instant normalized by the value object is bound
		assertThat(parameter).isEqualTo(instant.truncatedTo(ChronoUnit.MICROS));
	}

	@Test
	void rejectsATextThatIsNotAnInstantNamedAfterTheField() {
		// When a text that is not an instant is parsed
		// Then it is rejected as malformed, named after the field
		assertRejectedAsMalformedInstant(FIELD, "yesterday",
				() -> ValueParser.instant(SampleAt::new).parse(FIELD, "yesterday"));
	}

	@Test
	void bindsTheNameOfAConstantOfAnEnum() {
		// When the name of a constant of an enum is parsed
		Object parameter = ValueParser.enumeration(SortDirection.class).parse(FIELD, "DESC");

		// Then the name is bound
		assertThat(parameter).isEqualTo("DESC");
	}

	@Test
	void rejectsATextThatIsNotAConstantOfTheEnumWithTheAllowedOnes() {
		// When a text that is not exactly the name of a constant is parsed
		// Then it is rejected as unknown, with the allowed names
		assertRejectedAsUnknown(FIELD, "[ASC, DESC]", "desc",
				() -> ValueParser.enumeration(SortDirection.class).parse(FIELD, "desc"));
	}

	@ValueObjectName("sampleId")
	private static final class SampleId extends Id {

		SampleId(UUID value) {
			super(value);
		}

	}

	@ValueObjectName("sampleAt")
	private static final class SampleAt extends InstantValue {

		SampleAt(Instant value) {
			super(value);
		}

	}

}
