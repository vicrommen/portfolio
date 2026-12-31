package com.vromero.portfolio.shared_kernel.infrastructure.messaging.kafka.command;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import com.vromero.portfolio.shared_kernel.application.command.Command;

/**
 * Reads the commands from the messages of Kafka: the id, the type and the topic of the replies travel in headers,
 * and the payload is the value of the message, as JSON.
 */
class CommandParser {

	private static final String ID = "id";
	private static final String COMMAND_TYPE = "commandType";
	private static final String REPLY_TO = "replyTo";

	private final JsonMapper jsonMapper;

	CommandParser(JsonMapper jsonMapper) {
		this.jsonMapper = jsonMapper;
	}

	/**
	 * The command, with its payload as it was received: which class to read it into depends on its type.
	 *
	 * @throws UnprocessableCommandException if the message lacks its key or a header, or its id is not a UUID
	 */
	Command<String> parse(ConsumerRecord<String, String> message) {
		String id = header(message, ID);
		if (message.key() == null) {
			throw new UnprocessableCommandException("The command " + id + " has no key");
		}
		return new Command<>(uuid(id), header(message, COMMAND_TYPE), message.key(), header(message, REPLY_TO),
				message.value());
	}

	/**
	 * The payload of the command, read into the given class.
	 *
	 * @throws UnprocessableCommandException if it cannot be read
	 */
	<P> P payload(Command<String> command, Class<P> payloadType) {
		try {
			return jsonMapper.readValue(command.payload(), payloadType);
		}
		// Jackson rejects a message without a value as an illegal argument.
		catch (IllegalArgumentException | JacksonException unreadable) {
			throw unreadable(command.id().toString(), unreadable);
		}
	}

	private static UUID uuid(String id) {
		try {
			return UUID.fromString(id);
		}
		catch (IllegalArgumentException malformed) {
			throw unreadable(id, malformed);
		}
	}

	private static UnprocessableCommandException unreadable(String id, RuntimeException cause) {
		return new UnprocessableCommandException("The command " + id + " cannot be read", cause);
	}

	private static String header(ConsumerRecord<String, String> message, String name) {
		Header header = message.headers().lastHeader(name);
		if (header == null || header.value() == null) {
			throw new UnprocessableCommandException("The message has no header " + name);
		}
		return new String(header.value(), StandardCharsets.UTF_8);
	}

}
