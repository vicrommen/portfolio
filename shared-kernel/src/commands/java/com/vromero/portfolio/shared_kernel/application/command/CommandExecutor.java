package com.vromero.portfolio.shared_kernel.application.command;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.vromero.portfolio.shared_kernel.application.inbox.Inbox;
import com.vromero.portfolio.shared_kernel.application.inbox.MessageType;
import com.vromero.portfolio.shared_kernel.domain.BusinessRuleViolationException;
import com.vromero.portfolio.shared_kernel.domain.DomainException;
import com.vromero.portfolio.shared_kernel.domain.NotFoundException;

/**
 * Executes the commands: processes each one only once, and replies to its issuer.
 * <p>
 * The registration in the {@link Inbox}, the changes of the command and its reply are stored in one transaction,
 * so a command never changes anything without a reply, nor replies without its changes.
 */
public class CommandExecutor {

	private static final Logger log = LoggerFactory.getLogger(CommandExecutor.class);

	/** Longest duration of a command, which includes its wait for the rows that other transactions lock. */
	private static final int TIMEOUT_SECONDS = 2;

	private final Inbox inbox;
	private final ReplyPublisher replyPublisher;
	private final TransactionTemplate transaction;

	public CommandExecutor(Inbox inbox, ReplyPublisher replyPublisher, PlatformTransactionManager transactionManager) {
		this.inbox = inbox;
		this.replyPublisher = replyPublisher;
		this.transaction = new TransactionTemplate(transactionManager);
		// The limit of a use case is ignored inside a transaction that is already open.
		this.transaction.setTimeout(TIMEOUT_SECONDS);
	}

	/**
	 * Processes the command and publishes its reply: succeeded, or rejected if it breaks a business rule or refers
	 * to something that does not exist. Any other exception reaches the caller, with nothing stored, so the command
	 * can be processed again.
	 *
	 * @throws com.vromero.portfolio.shared_kernel.application.inbox.MessageAlreadyProcessedException if the
	 * command was already processed, whatever its reply
	 */
	public <C> void execute(Command<C> command, CommandProcessor<C> processor) {
		try {
			transaction.executeWithoutResult(status -> {
				inbox.register(command.id(), MessageType.COMMAND);
				processor.process(command.payload());
				replyPublisher.publish(new Reply.Succeeded(command));
			});
		}
		catch (BusinessRuleViolationException | NotFoundException rejection) {
			reject(command, rejection);
		}
	}

	/**
	 * Stores the rejection in another transaction, since that of the command was rolled back with its registration.
	 * The command is registered again, so that it is not accepted if it is delivered again later, once its issuer
	 * already knows that it was rejected.
	 */
	private void reject(Command<?> command, DomainException rejection) {
		transaction.executeWithoutResult(status -> {
			inbox.register(command.id(), MessageType.COMMAND);
			replyPublisher.publish(new Reply.Rejected(command, rejection.code(), rejection.getMessage()));
		});
		log.info("Command {} of type {} rejected: {}", command.id(), command.type(), rejection.code());
	}

}
