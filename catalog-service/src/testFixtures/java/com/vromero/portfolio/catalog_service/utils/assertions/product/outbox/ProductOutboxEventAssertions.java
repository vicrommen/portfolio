package com.vromero.portfolio.catalog_service.utils.assertions.product.outbox;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.vromero.portfolio.catalog_service.product.domain.Product;
import com.vromero.portfolio.shared_kernel.domain.money.Money;
import com.vromero.portfolio.shared_kernel.infrastructure.persistence.postgresql.OutboxEventEntity;

import tools.jackson.databind.json.JsonMapper;

/**
 * Reusable assertions for the events of the product stored in the outbox ({@link OutboxEventEntity}).
 * Types, members and values are literals: they are the contract that consumers rely on (ADR-0051).
 */
public final class ProductOutboxEventAssertions {

	private static final JsonMapper JSON = JsonMapper.builder().build();

	private ProductOutboxEventAssertions() {
	}

	/** The only event of the product in the outbox records that it was created ({@link #assertCreated}). */
	public static void assertPublishedAsCreated(Product expected, List<OutboxEventEntity> actual) {
		assertThat(actual).hasSize(1);
		assertCreated(expected, actual.getFirst());
	}

	/**
	 * The event records that the product was created: a {@code product.created.v1} event of the product,
	 * that happened when it was created, and whose payload carries its id, its name, its description and
	 * its price.
	 */
	public static void assertCreated(Product expected, OutboxEventEntity actual) {
		assertOfTheProduct(expected, "product.created.v1", actual);
		assertThat(actual.getOccurredAt()).isEqualTo(expected.createdAt().value());
		assertPayload("""
				{
				  "productId": "%s",
				  "name": %s,
				  "description": %s,
				  "price": %s,
				  "occurredAt": "%s"
				}
				""".formatted(expected.id().value(), text(expected.name().value()),
				text(expected.description().value()), money(expected.price()), expected.createdAt().value()), actual);
	}

	/**
	 * The only event added to the outbox, from the events the product had before to the ones it has now,
	 * records that its data changed ({@link #assertUpdated}).
	 */
	public static void assertPublishedAsUpdated(Product original, Product expected, List<OutboxEventEntity> before,
			List<OutboxEventEntity> actual) {
		List<OutboxEventEntity> added = added(before, actual);
		assertThat(added).hasSize(1);
		assertUpdated(original, expected, added.getFirst());
	}

	/**
	 * The event records that the data of the product changed: a {@code product.updated.v1} event of the
	 * product, that happened when it was last updated, and whose payload carries its id and the new values of
	 * the parts that are not as in the original product, with {@code null} for the others.
	 */
	public static void assertUpdated(Product original, Product expected, OutboxEventEntity actual) {
		String name = expected.name().equals(original.name()) ? "null" : text(expected.name().value());
		String description = expected.description().equals(original.description()) ? "null"
				: text(expected.description().value());
		String price = expected.price().equals(original.price()) ? "null" : money(expected.price());
		assertOfTheProduct(expected, "product.updated.v1", actual);
		assertThat(actual.getOccurredAt()).isEqualTo(expected.updatedAt().value());
		assertPayload("""
				{
				  "productId": "%s",
				  "name": %s,
				  "description": %s,
				  "price": %s,
				  "occurredAt": "%s"
				}
				""".formatted(expected.id().value(), name, description, price, expected.updatedAt().value()), actual);
	}

	/**
	 * The only event added to the outbox, from the events the product had before to the ones it has now,
	 * records that it was discontinued ({@link #assertDiscontinued}).
	 */
	public static void assertPublishedAsDiscontinued(Product expected, List<OutboxEventEntity> before,
			List<OutboxEventEntity> actual) {
		List<OutboxEventEntity> added = added(before, actual);
		assertThat(added).hasSize(1);
		assertDiscontinued(expected, added.getFirst());
	}

	/**
	 * The event records that the product was withdrawn from the catalog: a
	 * {@code product.discontinued.v1} event of the product, that happened when it was last updated, and
	 * whose payload carries its id.
	 */
	public static void assertDiscontinued(Product expected, OutboxEventEntity actual) {
		assertOfTheProduct(expected, "product.discontinued.v1", actual);
		assertThat(actual.getOccurredAt()).isEqualTo(expected.updatedAt().value());
		assertPayload("""
				{
				  "productId": "%s",
				  "occurredAt": "%s"
				}
				""".formatted(expected.id().value(), expected.updatedAt().value()), actual);
	}

	/**
	 * The only event added to the outbox, from the events the product had before to the ones it has now,
	 * records that it became available again ({@link #assertEnabled}).
	 */
	public static void assertPublishedAsEnabled(Product expected, List<OutboxEventEntity> before,
			List<OutboxEventEntity> actual) {
		List<OutboxEventEntity> added = added(before, actual);
		assertThat(added).hasSize(1);
		assertEnabled(expected, added.getFirst());
	}

	/**
	 * The event records that the product became available again: a {@code product.enabled.v1} event of the
	 * product, that happened when it was last updated, and whose payload carries its id.
	 */
	public static void assertEnabled(Product expected, OutboxEventEntity actual) {
		assertOfTheProduct(expected, "product.enabled.v1", actual);
		assertThat(actual.getOccurredAt()).isEqualTo(expected.updatedAt().value());
		assertPayload("""
				{
				  "productId": "%s",
				  "occurredAt": "%s"
				}
				""".formatted(expected.id().value(), expected.updatedAt().value()), actual);
	}

	/** An event of the given type of the product, with a version 4 id. */
	private static void assertOfTheProduct(Product expected, String expectedType, OutboxEventEntity actual) {
		assertThat(actual.getId().version()).isEqualTo(4);
		assertThat(actual.getAggregateType()).isEqualTo("product");
		assertThat(actual.getAggregateId()).isEqualTo(expected.id().value());
		assertThat(actual.getType()).isEqualTo(expectedType);
	}

	/** The payload is the expected JSON: the same members with the same values, in any order. */
	private static void assertPayload(String expectedJson, OutboxEventEntity actual) {
		assertThat(JSON.readTree(actual.getPayload())).isEqualTo(JSON.readTree(expectedJson));
	}

	/** The events that are not among the ones before. */
	private static List<OutboxEventEntity> added(List<OutboxEventEntity> before, List<OutboxEventEntity> actual) {
		Set<UUID> ids = before.stream().map(OutboxEventEntity::getId).collect(Collectors.toSet());
		return actual.stream().filter(event -> !ids.contains(event.getId())).toList();
	}

	/** An amount of money as JSON: its amount as text in plain notation and the code of its currency. */
	private static String money(Money money) {
		return """
				{ "amount": "%s", "currency": "%s" }
				""".formatted(money.amount().toPlainString(), money.currency().getCurrencyCode());
	}

	/** The value as a JSON string, escaped. */
	private static String text(String value) {
		return JSON.writeValueAsString(value);
	}

}
