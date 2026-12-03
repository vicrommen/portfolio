package com.vromero.portfolio.shared_kernel.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class ValueObjectNamesTest {

	@Test
	void readsTheNameOfAnAnnotatedType() {
		// When the name of an annotated type is read
		String name = ValueObjectNames.of(Annotated.class);

		// Then it is the name declared in the annotation
		assertThat(name).isEqualTo("annotated");
	}

	@Test
	void rejectsATypeWithoutAnnotation() {
		// When the name of a type without the annotation is read
		// Then it fails, since a value object without a public name is a programming error
		assertThatThrownBy(() -> ValueObjectNames.of(NotAnnotated.class))
				.isInstanceOf(IllegalStateException.class)
				.hasMessageContaining("must be annotated with @ValueObjectName");
	}

	@ValueObjectName("annotated")
	private static final class Annotated {
	}

	private static final class NotAnnotated {
	}

}
