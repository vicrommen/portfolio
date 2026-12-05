package com.vromero.portfolio.shared_kernel.domain;

import static com.vromero.portfolio.shared_kernel.utils.assertions.ListsAssertions.assertRejectedAsEmpty;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ListsAssertions.assertRejectedAsNullElement;
import static org.assertj.core.api.Assertions.assertThatNoException;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

class ListsTest {

	@Test
	void acceptsAListWithElements() {
		// Given a list with one element
		List<String> value = List.of("element");

		// When it is required not to be empty
		// Then it is accepted
		assertThatNoException().isThrownBy(() -> Lists.requireNotEmpty(ValueUtils.of("sample", value)));
	}

	@Test
	void rejectsAnEmptyList() {
		// Given a list without elements
		List<String> value = List.of();

		// When it is required not to be empty
		// Then it is rejected, named after the value
		assertRejectedAsEmpty("sample", () -> Lists.requireNotEmpty(ValueUtils.of("sample", value)));
	}

	@Test
	void acceptsAListWithoutNullElements() {
		// Given a list without null elements
		List<String> value = List.of("first", "second");

		// When it is required to have no null elements
		// Then it is accepted
		assertThatNoException().isThrownBy(() -> Lists.requireNoNullElements(ValueUtils.of("sample", value)));
	}

	@Test
	void rejectsANullElementNamedAfterItsPosition() {
		// Given a list whose second element is null
		List<String> value = Arrays.asList("first", null);

		// When it is required to have no null elements
		// Then it is rejected, named after the value and the position of the element
		assertRejectedAsNullElement("sample", 1, () -> Lists.requireNoNullElements(ValueUtils.of("sample", value)));
	}

}
