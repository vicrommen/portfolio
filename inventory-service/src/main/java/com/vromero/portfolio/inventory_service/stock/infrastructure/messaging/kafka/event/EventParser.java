package com.vromero.portfolio.inventory_service.stock.infrastructure.messaging.kafka.event;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.header.Header;
import org.springframework.stereotype.Component;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Reads the events from the messages of Kafka: the id and the name of the event travel in headers, and its
 * payload is the value of the message, as JSON (ADR-0092).
 */
@Component
class EventParser {

	private static final String ID = "id";
	private static final String EVENT_TYPE = "eventType";

	private final JsonMapper jsonMapper;

	EventParser(JsonMapper jsonMapper) {
		this.jsonMapper = jsonMapper;
	}

	/**
	 * The name of the event, read without its payload.
	 *
	 * @throws UnreadableEventException if the message does not have it
	 */
	String eventName(ConsumerRecord<String, String> message) {
		return header(message, EVENT_TYPE);
	}

	/**
	 * The event, with its payload read into the given class.
	 *
	 * @throws UnreadableEventException if the message has no id, or it is not a UUID, or the payload cannot be
	 * read into the class
	 */
	<E> Event<E> parse(ConsumerRecord<String, String> message, Class<E> payloadType) {
		String id = header(message, ID);
		try {
			return new Event<>(UUID.fromString(id), jsonMapper.readValue(message.value(), payloadType));
		}
		catch (IllegalArgumentException | JacksonException unreadable) {
			throw new UnreadableEventException("The event " + id + " cannot be read", unreadable);
		}
	}

	private static String header(ConsumerRecord<String, String> message, String name) {
		Header header = message.headers().lastHeader(name);
		if (header == null || header.value() == null) {
			throw new UnreadableEventException("The message has no header " + name);
		}
		return new String(header.value(), StandardCharsets.UTF_8);
	}

}
