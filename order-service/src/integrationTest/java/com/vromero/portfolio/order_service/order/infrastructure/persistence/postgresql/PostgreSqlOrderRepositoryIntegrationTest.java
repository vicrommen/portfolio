package com.vromero.portfolio.order_service.order.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertSameState;
import static com.vromero.portfolio.shared_kernel.utils.assertions.VersionAssertions.assertCreatedFrom;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;

import com.vromero.portfolio.order_service.AbstractIntegrationTest;
import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.OrderRepository;
import com.vromero.portfolio.order_service.utils.mothers.order.AddressMother;
import com.vromero.portfolio.order_service.utils.mothers.order.CustomerIdMother;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderLinesMother;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.InstantMother;
import com.vromero.portfolio.shared_kernel.utils.mothers.VersionMother;

class PostgreSqlOrderRepositoryIntegrationTest extends AbstractIntegrationTest {

	private final Clock clock = InstantMother.fixedClock();

	@Autowired
	private OrderRepository orderRepository;

	@Autowired
	private OrderJpaRepository orderJpaRepository;

	@Test
	void savesANewOrder() {
		// Given a newly placed order, without a version
		Order order = placeOrder();

		// When it is saved
		Order saved = orderRepository.save(order);

		// Then it is returned with its first version, and stored as it was, lines included
		assertCreatedFrom(0, saved.version());
		assertSameState(OrderMother.withVersion(order, saved.version()), saved);
		assertSameState(saved, stored(order));
	}

	@Test
	void savesAChangeAndReturnsTheNewVersion() {
		// Given a stored order
		Order saved = orderRepository.save(placeOrder());

		// When it is changed and saved again
		Order confirmed = orderRepository.save(saved.confirm(clock).value());

		// Then it is returned with the next version, as it is stored
		assertCreatedFrom(saved.version().value() + 1, confirmed.version());
		assertSameState(confirmed, stored(saved));
	}

	@Test
	void rejectsANewOrderWhoseIdIsAlreadyStored() {
		// Given a new order that has already been saved
		Order order = placeOrder();
		orderRepository.save(order);

		// When it is saved again as a new order
		// Then it is rejected by the primary key
		assertThatThrownBy(() -> orderRepository.save(order)).isInstanceOf(DataIntegrityViolationException.class);
	}

	@Test
	void rejectsAnOrderChangedByAnotherOperation() {
		// Given a stored order, loaded by two operations, that one of them has already changed
		Order saved = orderRepository.save(placeOrder());
		orderRepository.save(saved.confirm(clock).value());

		// When the other one saves its own change
		Order outdated = saved.changeShippingAddress(saved.version(), AddressMother.inFrance(), clock).value();

		// Then it is rejected as a version conflict
		assertThatThrownBy(() -> orderRepository.save(outdated)).isInstanceOf(OptimisticLockingFailureException.class);
	}

	@Test
	void rejectsAnOrderThatIsNotStored() {
		// Given an order with a version that is not stored
		Order order = OrderMother.withVersion(OrderMother.random(), VersionMother.stored());

		// When it is saved
		// Then it is rejected as a version conflict
		assertThatThrownBy(() -> orderRepository.save(order)).isInstanceOf(OptimisticLockingFailureException.class);
	}

	private Order placeOrder() {
		return Order.place(CustomerIdMother.random(), OrderLinesMother.random(), AddressMother.random(), clock)
				.value();
	}

	private Order stored(Order order) {
		return OrderMapper.toDomain(orderJpaRepository.findById(order.id().value()).orElseThrow());
	}

}
