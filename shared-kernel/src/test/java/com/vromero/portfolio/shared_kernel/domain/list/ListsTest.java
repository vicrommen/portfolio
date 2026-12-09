package com.vromero.portfolio.shared_kernel.domain.list;

import static com.vromero.portfolio.shared_kernel.utils.assertions.ListsAssertions.assertRejectedAsEmpty;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ListsAssertions.assertRejectedAsNullElement;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValidationsAssertions.assertRejectedAsNull;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatNoException;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.vromero.portfolio.shared_kernel.domain.ValueUtils;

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

	@Test
	void returnsAnImmutableCopyOfAValidList() {
		// Given a mutable list without null elements
		List<String> value = new ArrayList<>(List.of("first", "second"));

		// When it is required
		List<String> required = Lists.require(ValueUtils.of("sample", value));
		value.add("third");

		// Then it returns an immutable copy, unaffected by later changes to the original
		assertThat(required).containsExactly("first", "second");
		assertThat(required).isUnmodifiable();
	}

	@Test
	void requireAcceptsAnEmptyList() {
		// Given a list without elements
		List<String> value = List.of();

		// When it is required
		List<String> required = Lists.require(ValueUtils.of("sample", value));

		// Then it is accepted
		assertThat(required).isEmpty();
	}

	@Test
	void requireRejectsANullList() {
		// Given no list
		// When it is required
		// Then it is rejected, named after the value
		assertRejectedAsNull("sample", () -> Lists.require(ValueUtils.<List<String>>of("sample", null)));
	}

	@Test
	void requireRejectsANullElementNamedAfterItsPosition() {
		// Given a list whose second element is null
		List<String> value = Arrays.asList("first", null);

		// When it is required
		// Then it is rejected, named after the value and the position of the element
		assertRejectedAsNullElement("sample", 1, () -> Lists.require(ValueUtils.of("sample", value)));
	}

}
