package com.vromero.portfolio.shared_kernel.infrastructure.persistence.hql;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.shared_kernel.utils.mothers.hql.FieldsMother;

class FieldTest {

	@Test
	void convertsAValueWithItsConverter() {
		// Given a field whose values are instants
		Field field = FieldsMother.createdAt();

		// When a raw value is converted
		Object parameter = field.convert("2026-01-01T00:00:00Z");

		// Then it returns the parameter to bind
		assertThat(parameter).isEqualTo(Instant.parse("2026-01-01T00:00:00Z"));
	}

	@Test
	void comparesWithCaseByDefault() {
		// Given a field declared without ignoring case
		Field field = FieldsMother.status();

		// When it is asked whether it ignores case
		// Then it does not
		assertThat(field.isIgnoringCase()).isFalse();
	}

	@Test
	void keepsItsPartsWhenItIgnoresCase() {
		// Given a field declared ignoring case
		Field field = FieldsMother.name();

		// When its parts are read
		// Then it ignores case and keeps its name and path
		assertThat(field.isIgnoringCase()).isTrue();
		assertThat(field.name()).isEqualTo("name");
		assertThat(field.path()).isEqualTo("o.name");
	}

}
