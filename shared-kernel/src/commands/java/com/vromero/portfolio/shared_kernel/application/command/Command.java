package com.vromero.portfolio.shared_kernel.application.command;

import java.util.UUID;

/**
 * Something that another microservice, its issuer, asks this one to do.
 *
 * @param id the id of the command, the same one each time it is delivered
 * @param type the kind of command and its version: for example, {@code reserve-stock.v1}
 * @param key what the command belongs to for its issuer, such as the process that sent it. Its reply has the same
 * one, so the issuer receives the replies of a process in order
 * @param replyTo where the issuer reads the replies
 * @param payload what is asked for
 */
public record Command<C>(UUID id, String type, String key, String replyTo, C payload) {

	/** The same command with its payload in another form. */
	public <T> Command<T> withPayload(T newPayload) {
		return new Command<>(id, type, key, replyTo, newPayload);
	}

}
