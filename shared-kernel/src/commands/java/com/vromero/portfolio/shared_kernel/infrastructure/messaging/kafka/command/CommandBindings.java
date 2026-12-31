package com.vromero.portfolio.shared_kernel.infrastructure.messaging.kafka.command;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * The {@link CommandBinding}s of the service, by the type of their command.
 */
class CommandBindings {

	private final Map<String, CommandBinding<?, ?>> bindingsByCommandType;

	/**
	 * @throws IllegalStateException if two bindings receive the same command
	 */
	CommandBindings(List<CommandBinding<?, ?>> bindings) {
		this.bindingsByCommandType = bindings.stream()
				.collect(Collectors.toUnmodifiableMap(CommandBinding::commandType, binding -> binding,
						(first, second) -> {
							throw new IllegalStateException("Two command bindings receive " + first.commandType() + ": "
									+ first.getClass().getName() + " and " + second.getClass().getName());
						}));
	}

	/**
	 * The binding of the commands of the given type.
	 *
	 * @throws UnprocessableCommandException if there is none: unlike an event, a command is addressed to this
	 * service, and its issuer waits for a reply, so it is never ignored
	 */
	CommandBinding<?, ?> get(String commandType) {
		CommandBinding<?, ?> binding = bindingsByCommandType.get(commandType);
		if (binding == null) {
			throw new UnprocessableCommandException("The command " + commandType + " is not processed by this service");
		}
		return binding;
	}

}
