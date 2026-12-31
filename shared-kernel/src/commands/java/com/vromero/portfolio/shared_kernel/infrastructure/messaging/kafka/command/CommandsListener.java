package com.vromero.portfolio.shared_kernel.infrastructure.messaging.kafka.command;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;

import com.vromero.portfolio.shared_kernel.application.command.Command;
import com.vromero.portfolio.shared_kernel.application.command.CommandExecutor;
import com.vromero.portfolio.shared_kernel.application.inbox.MessageAlreadyProcessedException;

/**
 * Listens to the commands sent to this service, all of them in one topic named after it, and executes each one with
 * the processor of its {@link CommandBinding}.
 * <p>
 * A command already processed is discarded here, so it is never retried (ADR-0111). A rejected one is not a
 * failure: {@link CommandExecutor} replies to it.
 * <p>
 * Each environment sets how many threads process them, {@code commands.concurrency}, one by default. Each partition
 * is read by one thread, so the commands with the same key keep their order, and those above the number of
 * partitions stay idle.
 */
class CommandsListener {

	private static final Logger log = LoggerFactory.getLogger(CommandsListener.class);

	private final CommandParser commandParser;
	private final ReplyTopics replyTopics;
	private final CommandBindings commandBindings;
	private final CommandExecutor commandExecutor;

	CommandsListener(CommandParser commandParser, ReplyTopics replyTopics, CommandBindings commandBindings,
			CommandExecutor commandExecutor) {
		this.commandParser = commandParser;
		this.replyTopics = replyTopics;
		this.commandBindings = commandBindings;
		this.commandExecutor = commandExecutor;
	}

	@KafkaListener(topics = "${spring.application.name}.commands", concurrency = "${commands.concurrency:1}")
	void listen(ConsumerRecord<String, String> message) {
		Command<String> command = commandParser.parse(message);
		replyTopics.validateExists(command.replyTo());
		execute(command, commandBindings.get(command.type()));
	}

	private <P extends CommandPayload<C>, C> void execute(Command<String> command, CommandBinding<P, C> binding) {
		P payload = commandParser.payload(command, binding.payloadType());
		try {
			commandExecutor.execute(command.withPayload(payload.toCommand()), binding.processor());
		}
		catch (MessageAlreadyProcessedException repeated) {
			log.debug("Command {} with key {} discarded: {}", command.type(), command.key(), repeated.getMessage());
		}
	}

}
