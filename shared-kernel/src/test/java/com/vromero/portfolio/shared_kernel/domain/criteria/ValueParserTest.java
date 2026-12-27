package com.vromero.portfolio.shared_kernel.domain.criteria;

import static com.vromero.portfolio.shared_kernel.utils.assertions.IdAssertions.assertRejectedAsNotVersion4;
import static com.vromero.portfolio.shared_kernel.utils.assertions.NumbersAssertions.assertRejectedAsTooSmall;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.ValueParserAssertions.assertRejectedAsInvalidCurrency;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.ValueParserAssertions.assertRejectedAsMalformedDecimal;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.ValueParserAssertions.assertRejectedAsMalformedInstant;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.ValueParserAssertions.assertRejectedAsMalformedInteger;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.ValueParserAssertions.assertRejectedAsMalformedUuid;
import static com.vromero.portfolio.shared_kernel.utils.assertions.criteria.ValueParserAssertions.assertRejectedAsUnknown;
import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.vromero.portfolio.shared_kernel.domain.Value;
import com.vromero.portfolio.shared_kernel.domain.ValueObjectName;
import com.vromero.portfolio.shared_kernel.domain.id.Id;
import com.vromero.portfolio.shared_kernel.domain.number.Numbers;
import com.vromero.portfolio.shared_kernel.domain.time.InstantValue;
import com.vromero.portfolio.shared_kernel.utils.mothers.IdMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;

class ValueParserTest {

	private static final String FIELD = "field";

	@Test
	void returnsTheValueOfTheValueObjectOfAUuid() {
		// Given the text of a valid UUID
		UUID uuid = IdMother.validValue();

		// When it is parsed with an identifier
		Object value = ValueParser.uuid(SampleId::new).parse(FIELD, uuid.toString());

		// Then it returns the UUID of the identifier
		assertThat(value).isEqualTo(uuid);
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
	void returnsTheValueOfTheValueObjectOfAnInstant() {
		// Given the text of an instant with nanoseconds
		Instant instant = InstantMother.withNanoseconds();

		// When it is parsed with an instant value object
		Object value = ValueParser.instant(SampleAt::new).parse(FIELD, instant.toString());

		// Then it returns the instant normalized by the value object
		assertThat(value).isEqualTo(instant.truncatedTo(ChronoUnit.MICROS));
	}

	@Test
	void rejectsATextThatIsNotAnInstantNamedAfterTheField() {
		// When a text that is not an instant is parsed
		// Then it is rejected as malformed, named after the field
		assertRejectedAsMalformedInstant(FIELD, "yesterday",
				() -> ValueParser.instant(SampleAt::new).parse(FIELD, "yesterday"));
	}

	@Test
	void returnsTheValueOfTheValueObjectOfAnInteger() {
		// When the text of an integer is parsed with an integer value object
		Object value = ValueParser.integer(SampleUnits::new).parse(FIELD, "7");

		// Then it returns the integer of the value object
		assertThat(value).isEqualTo(7);
	}

	@ParameterizedTest
	@ValueSource(strings = { "many", "", " 7", "1.5", "2147483648" })
	void rejectsATextThatIsNotAnIntegerNamedAfterTheField(String text) {
		// When a text that is not an integer, or is out of the range of one, is parsed
		// Then it is rejected as malformed, named after the field
		assertRejectedAsMalformedInteger(FIELD, text,
				() -> ValueParser.integer(SampleUnits::new).parse(FIELD, text));
	}

	@Test
	void rejectsAnIntegerTheValueObjectDoesNotAcceptNamedAfterTheValueObject() {
		// When an integer below the minimum of the value object is parsed
		// Then it is rejected by the value object, named after it
		assertRejectedAsTooSmall("sampleUnits", 0, -1,
				() -> ValueParser.integer(SampleUnits::new).parse(FIELD, "-1"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "12.50", "12", "0", "-0.01" })
	void returnsADecimal(String text) {
		// When the text of a decimal in plain notation is parsed
		Object value = ValueParser.decimal().parse(FIELD, text);

		// Then it returns the decimal
		assertThat(value).isEqualTo(new BigDecimal(text));
	}

	@ParameterizedTest
	@ValueSource(strings = { "cheap", "", " 12.50", "12,50", "12.", ".5", "+12", "1E+9", "1e1000000000" })
	void rejectsATextThatIsNotADecimalInPlainNotationNamedAfterTheField(String text) {
		// When a text that is not a decimal, or has an exponent, is parsed
		// Then it is rejected as malformed, named after the field
		assertRejectedAsMalformedDecimal(FIELD, text, () -> ValueParser.decimal().parse(FIELD, text));
	}

	@Test
	void returnsTheCodeOfACurrency() {
		// When the code of a currency is parsed
		Object value = ValueParser.currency().parse(FIELD, "EUR");

		// Then it returns the code
		assertThat(value).isEqualTo("EUR");
	}

	@ParameterizedTest
	@ValueSource(strings = { "ZZZ", "eur", "euro", "" })
	void rejectsATextThatIsNotTheCodeOfACurrencyNamedAfterTheField(String text) {
		// When a text that is not exactly the code of a currency is parsed
		// Then it is rejected, named after the field
		assertRejectedAsInvalidCurrency(FIELD, text, () -> ValueParser.currency().parse(FIELD, text));
	}

	@Test
	void returnsTheConstantOfAnEnumWithThatName() {
		// When the name of a constant of an enum is parsed
		Object value = ValueParser.enumeration(SortDirection.class).parse(FIELD, "DESC");

		// Then it returns the constant
		assertThat(value).isEqualTo(SortDirection.DESC);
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

	@ValueObjectName("sampleUnits")
	private static final class SampleUnits extends Value<Integer> {

		SampleUnits(Integer value) {
			super(value);
		}

		@Override
		protected void validate() {
			Numbers.requireAtLeast(this, 0);
		}

	}

	@ValueObjectName("sampleAt")
	private static final class SampleAt extends InstantValue {

		SampleAt(Instant value) {
			super(value);
		}

	}

}
