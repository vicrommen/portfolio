package com.vromero.portfolio.shared_kernel.infrastructure.messaging.kafka.command;

import java.util.List;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.context.annotation.Bean;
import org.springframework.transaction.PlatformTransactionManager;

import tools.jackson.databind.json.JsonMapper;

import com.vromero.portfolio.shared_kernel.application.command.CommandExecutor;
import com.vromero.portfolio.shared_kernel.application.command.ReplyPublisher;
import com.vromero.portfolio.shared_kernel.application.inbox.Inbox;

/**
 * Processing of the commands of a microservice that requires the {@code commands} feature of the shared kernel
 * (ADR-0057), once it declares a {@link CommandBinding}. Without any, it listens to no topic.
 */
@AutoConfiguration
@ConditionalOnBean(CommandBinding.class)
public class CommandsAutoConfiguration {

	@Bean
	CommandExecutor commandExecutor(Inbox inbox, ReplyPublisher replyPublisher,
			PlatformTransactionManager transactionManager) {
		return new CommandExecutor(inbox, replyPublisher, transactionManager);
	}

	@Bean
	CommandsListener commandsListener(JsonMapper jsonMapper, List<CommandBinding<?, ?>> commandBindings,
			CommandExecutor commandExecutor) {
		return new CommandsListener(new CommandParser(jsonMapper), new CommandBindings(commandBindings),
				commandExecutor);
	}

}
