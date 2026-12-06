package com.vromero.portfolio.order_service.order.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertRejectedAsTotalMismatch;
import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertSameState;
import static com.vromero.portfolio.order_service.utils.assertions.order.QuantityAssertions.assertRejectedAsBelowMinimum;
import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.OrderLines;
import com.vromero.portfolio.order_service.order.domain.OrderStatus;
import com.vromero.portfolio.order_service.order.domain.Total;
import com.vromero.portfolio.order_service.utils.mothers.order.AddressMother;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderLineMother;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderLinesMother;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderMother;
import com.vromero.portfolio.order_service.utils.mothers.order.PriceMother;
import com.vromero.portfolio.order_service.utils.mothers.order.QuantityMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.VersionMother;

class OrderMapperTest {

	private final Clock clock = InstantMother.fixedClock();

	@Test
	void rebuildsAnOrderWithEveryPart() {
		// Given a stored order whose address has every optional part
		Order order = OrderMother.withShippingAddress(OrderMother.random(), AddressMother.inSpain());

		// When it is mapped to an entity and back
		Order rebuilt = OrderMapper.toDomain(OrderMapper.toEntity(order), clock);

		// Then every part is kept
		assertSameState(order, rebuilt);
	}

	@Test
	void rebuildsAnOrderWithoutOptionalParts() {
		// Given an order without reasons and whose address has no optional parts
		Order order = OrderMother.withShippingAddress(OrderMother.random(),
				AddressMother.inSpainWithoutOptionalParts());

		// When it is mapped to an entity and back
		OrderEntity entity = OrderMapper.toEntity(order);
		Order rebuilt = OrderMapper.toDomain(entity, clock);

		// Then the missing parts are stored as null and rebuilt as missing
		assertThat(entity.getShippingLine2()).isNull();
		assertThat(entity.getShippingRegion()).isNull();
		assertThat(entity.getCancellationReason()).isNull();
		assertThat(entity.getRejectionReason()).isNull();
		assertSameState(order, rebuilt);
	}

	@Test
	void rebuildsACancelledOrderWithItsReason() {
		// Given a cancelled order, which has a cancellation reason
		Order order = OrderMother.withStatus(OrderMother.random(), OrderStatus.CANCELLED);

		// When it is mapped to an entity and back
		Order rebuilt = OrderMapper.toDomain(OrderMapper.toEntity(order), clock);

		// Then the reason is kept
		assertSameState(order, rebuilt);
	}

	@Test
	void rebuildsARejectedOrderWithItsReason() {
		// Given a rejected order, which has a rejection reason
		Order order = OrderMother.withStatus(OrderMother.random(), OrderStatus.REJECTED);

		// When it is mapped to an entity and back
		Order rebuilt = OrderMapper.toDomain(OrderMapper.toEntity(order), clock);

		// Then the reason is kept
		assertSameState(order, rebuilt);
	}

	@Test
	void mapsTheInitialVersionToNull() {
		// Given an order that has never been stored
		Order order = OrderMother.withVersion(OrderMother.random(), VersionMother.initial());

		// When it is mapped to an entity
		OrderEntity entity = OrderMapper.toEntity(order);

		// Then the entity has no version, so it is inserted as a new one
		assertThat(entity.getVersion()).isNull();
	}

	@Test
	void keepsAStoredVersion() {
		// Given an order that has been stored
		Order order = OrderMother.withVersion(OrderMother.random(), VersionMother.stored());

		// When it is mapped to an entity
		OrderEntity entity = OrderMapper.toEntity(order);

		// Then the entity has the same version
		assertThat(entity.getVersion()).isEqualTo(VersionMother.storedValue());
	}

	@Test
	void storesAmountsAsText() {
		// Given an order with a line of 12.50 EUR
		Order order = withSingleLineOf("12.50");

		// When it is mapped to an entity
		OrderEntity entity = OrderMapper.toEntity(order);

		// Then the amount of the line is stored as text, with the decimals of the currency
		MoneyJson unitPrice = entity.getLines().getFirst().unitPrice();
		assertThat(unitPrice.amount()).isEqualTo("12.50");
		assertThat(unitPrice.currency()).isEqualTo("EUR");
	}

	@Test
	void rejectsAStoredTotalThatIsNotTheTotalOfTheLines() {
		// Given a stored order whose total is not the total of its lines
		Order order = OrderMother.random();
		OrderEntity entity = withTotalAmount(OrderMapper.toEntity(order), order.total().amount().add(BigDecimal.ONE));

		// When it is rebuilt
		// Then it is rejected because of the total
		assertRejectedAsTotalMismatch(order.total(), Total.of(entity.getTotalAmount(), order.total().currency()),
				() -> OrderMapper.toDomain(entity, clock));
	}

	@Test
	void rejectsAStoredLineWithAnInvalidQuantity() {
		// Given a stored order with a line below the minimum quantity
		OrderEntity stored = OrderMapper.toEntity(OrderMother.random());
		OrderLineJson line = stored.getLines().getFirst();
		int quantity = QuantityMother.belowMinimum();
		OrderEntity entity = withLines(stored,
				List.of(new OrderLineJson(line.productId(), line.productName(), line.unitPrice(), quantity)));

		// When it is rebuilt
		// Then it is rejected because of the quantity
		assertRejectedAsBelowMinimum(quantity, () -> OrderMapper.toDomain(entity, clock));
	}

	private static Order withSingleLineOf(String unitPrice) {
		OrderLines lines = OrderLinesMother.of(OrderLineMother.withUnitPrice(OrderLineMother.random(),
				PriceMother.inEuros(unitPrice)));
		return OrderMother.withLines(OrderMother.random(), lines, lines.total());
	}

	private static OrderEntity withTotalAmount(OrderEntity entity, BigDecimal totalAmount) {
		return new OrderEntity(entity.getId(), entity.getCustomerId(), entity.getStatus(), entity.getLines(),
				totalAmount, entity.getTotalCurrency(), entity.getShippingLine1(), entity.getShippingLine2(),
				entity.getShippingCity(), entity.getShippingRegion(), entity.getShippingPostalCode(),
				entity.getShippingCountry(), entity.getCancellationReason(), entity.getRejectionReason(),
				entity.getCreatedAt(), entity.getUpdatedAt(), entity.getVersion());
	}

	private static OrderEntity withLines(OrderEntity entity, List<OrderLineJson> lines) {
		return new OrderEntity(entity.getId(), entity.getCustomerId(), entity.getStatus(), lines,
				entity.getTotalAmount(), entity.getTotalCurrency(), entity.getShippingLine1(),
				entity.getShippingLine2(), entity.getShippingCity(), entity.getShippingRegion(),
				entity.getShippingPostalCode(), entity.getShippingCountry(), entity.getCancellationReason(),
				entity.getRejectionReason(), entity.getCreatedAt(), entity.getUpdatedAt(), entity.getVersion());
	}

}
