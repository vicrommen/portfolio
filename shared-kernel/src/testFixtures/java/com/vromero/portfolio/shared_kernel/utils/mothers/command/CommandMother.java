package com.vromero.portfolio.shared_kernel.utils.mothers.command;

import com.vromero.portfolio.shared_kernel.application.command.Command;
import com.vromero.portfolio.shared_kernel.domain.id.Uuid;

/**
 * Object mother for {@link Command}.
 */
public final class CommandMother {

	private CommandMother() {
	}

	/** A new command of another service, with the given payload. */
	public static <C> Command<C> withPayload(C payload) {
		return new Command<>(Uuid.generate(), "rename-sample.v1", Uuid.generate().toString(), "sample-service.replies",
				payload);
	}

}
