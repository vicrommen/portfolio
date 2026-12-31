package com.vromero.portfolio.shared_kernel.infrastructure.messaging.kafka.command;

import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Stream;

import org.apache.kafka.common.errors.InvalidTopicException;
import org.apache.kafka.common.errors.UnknownTopicOrPartitionException;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaAdminOperations;

/**
 * The topics where the issuers of the commands read their replies.
 * <p>
 * Each one must exist before its command is processed: the connector that publishes the outbox retries a reply to a
 * missing topic forever, and everything stored after it, events included, waits behind it.
 */
class ReplyTopics {

	private final KafkaAdminOperations kafkaAdmin;

	/** Those already found, so Kafka is asked only once for each one. The missing ones may be created later. */
	private final Set<String> existing = ConcurrentHashMap.newKeySet();

	ReplyTopics(KafkaAdminOperations kafkaAdmin) {
		this.kafkaAdmin = kafkaAdmin;
	}

	/**
	 * @throws UnprocessableCommandException if there is no topic with that name
	 * @throws KafkaException if Kafka cannot tell whether it exists
	 */
	void validateExists(String topic) {
		if (existing.contains(topic)) {
			return;
		}
		try {
			kafkaAdmin.describeTopics(topic);
		}
		catch (KafkaException failure) {
			if (isMissing(failure)) {
				throw new UnprocessableCommandException("The topic for the reply, " + topic + ", does not exist",
						failure);
			}
			throw failure;
		}
		existing.add(topic);
	}

	/** Whether any of the causes is that the topic does not exist, or that its name is not a valid one. */
	private static boolean isMissing(Throwable failure) {
		return Stream.iterate(failure, Objects::nonNull, Throwable::getCause)
				.anyMatch(cause -> cause instanceof UnknownTopicOrPartitionException
						|| cause instanceof InvalidTopicException);
	}

}
