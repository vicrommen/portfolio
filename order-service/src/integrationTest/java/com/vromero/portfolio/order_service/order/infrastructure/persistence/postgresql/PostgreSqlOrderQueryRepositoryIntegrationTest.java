package com.vromero.portfolio.order_service.order.infrastructure.persistence.postgresql;

import static com.vromero.portfolio.order_service.utils.assertions.order.OrderAssertions.assertSameState;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.vromero.portfolio.order_service.AbstractIntegrationTest;
import com.vromero.portfolio.order_service.order.domain.Order;
import com.vromero.portfolio.order_service.order.domain.OrderQueryRepository;
import com.vromero.portfolio.order_service.order.domain.OrderRepository;
import com.vromero.portfolio.order_service.utils.mothers.order.AddressMother;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderIdMother;
import com.vromero.portfolio.order_service.utils.mothers.order.OrderMother;

class PostgreSqlOrderQueryRepositoryIntegrationTest extends AbstractIntegrationTest {

	@Autowired
	private OrderQueryRepository orderQueryRepository;

	@Autowired
	private OrderRepository orderRepository;

	@Test
	void findsAStoredOrder() {
		// Given a stored order whose address has every optional part
		Order order = OrderMother.withShippingAddress(OrderMother.random(), AddressMother.inSpain());
		Order saved = orderRepository.save(OrderMother.withVersion(order, null));

		// When it is searched by its id
		Optional<Order> found = orderQueryRepository.findById(saved.id());

		// Then it is found as it was stored, with its version
		assertThat(found).isPresent();
		assertSameState(saved, found.get());
	}

	@Test
	void findsNothingForAnOrderThatIsNotStored() {
		// Given an order id that is not stored
		// When it is searched
		Optional<Order> found = orderQueryRepository.findById(OrderIdMother.random());

		// Then nothing is found
		assertThat(found).isEmpty();
	}

}
