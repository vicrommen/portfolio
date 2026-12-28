package com.vromero.portfolio.inventory_service.utils.assertions.stock.messaging.kafka;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.Header;

/** Assertions on the messages of a dead letter queue. */
public final class DeadLetterAssertions {

	private DeadLetterAssertions() {
	}

	/**
	 * The message was sent once to the queue, as it was received (key, value and every header), with the topic
	 * it comes from and the reason of its failure.
	 */
	public static void assertDeadLetter(ProducerRecord<String, String> expected, String expectedReason,
			List<ConsumerRecord<String, String>> actual) {
		assertThat(actual).hasSize(1);
		ConsumerRecord<String, String> deadLetter = actual.getFirst();
		assertThat(deadLetter.key()).isEqualTo(expected.key());
		assertThat(deadLetter.value()).isEqualTo(expected.value());
		assertThat(deadLetter.headers()).contains(expected.headers().toArray());
		assertThat(header("kafka_dlt-original-topic", deadLetter)).isEqualTo(expected.topic());
		assertThat(header("kafka_dlt-exception-message", deadLetter)).endsWith("; " + expectedReason);
	}

	private static String header(String name, ConsumerRecord<String, String> message) {
		Header header = message.headers().lastHeader(name);
		assertThat(header).as(name).isNotNull();
		return new String(header.value(), StandardCharsets.UTF_8);
	}

}
