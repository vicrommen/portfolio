package com.vromero.portfolio.shared_kernel.infrastructure.outbox;

import java.util.List;

import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.vromero.portfolio.shared_kernel.domain.aggregate.DomainEvent;
import com.vromero.portfolio.shared_kernel.domain.aggregate.EventPublisher;

/**
 * Decorates the adapter of the {@link EventPublisher} port: publishes the events with the adapter, and
 * then notifies the {@link EventPublisherObserver}s of each one. The observers do not depend on how the adapter
 * stores the events, and the adapter does not know about them.
 * <p>
 * If the adapter rejects any event, none is notified.
 * <p>
 * It is the bean of the port, so it requires the transaction of the caller, as the port requires
 * (ADR-0078): the adapter it creates is not a bean, and its own {@code @Transactional} is not applied.
 * Not {@code final}, so Spring can proxy it.
 */
public class ObservedEventPublisher implements EventPublisher {

	private final EventPublisher adapter;
	private final List<EventPublisherObserver> observers;

	public ObservedEventPublisher(EventPublisher adapter, List<EventPublisherObserver> observers) {
		this.adapter = adapter;
		this.observers = List.copyOf(observers);
	}

	/**
	 * @throws org.springframework.transaction.IllegalTransactionStateException if there is no transaction
	 */
	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public void publishAll(List<? extends DomainEvent> events) {
		adapter.publishAll(events);
		events.forEach(event -> observers.forEach(observer -> observer.published(event)));
	}

	/**
	 * Overridden only to require the transaction: the proxy of Spring does not see the call that the inherited
	 * method makes to {@link #publishAll}.
	 *
	 * @throws org.springframework.transaction.IllegalTransactionStateException if there is no transaction
	 */
	@Override
	@Transactional(propagation = Propagation.MANDATORY)
	public void publish(DomainEvent event) {
		EventPublisher.super.publish(event);
	}

}
