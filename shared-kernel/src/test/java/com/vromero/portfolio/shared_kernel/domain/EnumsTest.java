package com.vromero.portfolio.shared_kernel.domain;

import static com.vromero.portfolio.shared_kernel.utils.assertions.EnumsAssertions.assertRejectedAsUnknown;
import static com.vromero.portfolio.shared_kernel.utils.assertions.ValueObjectAssertions.assertNothingCreatedFromNull;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.shared_kernel.domain.criteria.SortDirection;

class EnumsTest {

	private static final String NAME = "direction";

	@Test
	void readsTheConstantWithThatName() {
		// When the name of a constant is read
		SortDirection direction = Enums.of(NAME, SortDirection.class, "DESC");

		// Then it is that constant
		assertThat(direction).isEqualTo(SortDirection.DESC);
	}

	@Test
	void createsNothingFromAMissingText() {
		// When a missing text is read
		// Then there is no constant, for its holder to decide whether it is mandatory
		assertNothingCreatedFromNull(() -> Enums.of(NAME, SortDirection.class, null));
	}

	@Test
	void rejectsATextThatIsNotTheNameOfAConstant() {
		// When a text that is not the exact name of a constant is read
		// Then it is rejected, listing the allowed names
		assertRejectedAsUnknown(NAME, "[ASC, DESC]", "desc", () -> Enums.of(NAME, SortDirection.class, "desc"));
	}

}
