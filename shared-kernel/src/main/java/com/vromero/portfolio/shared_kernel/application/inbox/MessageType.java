package com.vromero.portfolio.shared_kernel.application.inbox;

/**
 * The kinds of messages that a microservice processes. The id of a message is unique only among those of its
 * type, so two messages of different types can share it.
 * <p>
 * The inbox stores the names of the constants, so renaming one requires migrating the stored messages.
 */
public enum MessageType {

	/** Something that happened in another microservice. */
	EVENT,

	/** Something that another microservice asks this one to do. */
	COMMAND

}
