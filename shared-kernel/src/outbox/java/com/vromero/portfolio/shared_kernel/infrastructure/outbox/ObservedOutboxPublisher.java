package com.vromero.portfolio.shared_kernel.infrastructure.outbox;

import java.util.List;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.shared_kernel.domain.aggregate.DomainEvent;
import com.vromero.portfolio.shared_kernel.domain.aggregate.OutboxPublisher;

/**
 * Decorates the adapter of the {@link OutboxPublisher} port: publishes each event with the adapter, and
 * then notifies the {@link OutboxPublisherObserver}s. The observers do not depend on how the adapter
 * stores the events, and the adapter does not know about them.
 * <p>
 * An event that the adapter rejects is not notified.
 * <p>
 * It is the bean of the port, so it requires the transaction of the caller, as the port requires
 * (ADR-0078): the adapter it creates is not a bean, and its own {@code @Transactional} is not applied.
 * Not {@code final}, so Spring can proxy it.
 */
public class ObservedOutboxPublisher implements OutboxPublisher {

	private final OutboxPublisher adapter;
	private final List<OutboxPublisherObserver> observers;

	public ObservedOutboxPublisher(OutboxPublisher adapter, List<OutboxPublisherObserver> observers) {
		this.adapter = adapter;
		this.observers = List.copyOf(observers);
	}

	/**
	 * @throws org.springframework.transaction.IllegalTransactionStateException if there is no transaction
	 */
	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public void publish(DomainEvent event) {
		adapter.publish(event);
		observers.forEach(observer -> observer.published(event));
	}

}
