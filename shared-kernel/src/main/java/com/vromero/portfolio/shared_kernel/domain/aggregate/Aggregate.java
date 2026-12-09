package com.vromero.portfolio.shared_kernel.domain.aggregate;

import com.vromero.portfolio.shared_kernel.domain.id.Id;

/**
 * Root of an aggregate: the consistency boundary of a domain model, identified by its {@link Id}.
 * <p>
 * Implementing it marks a class as an aggregate root, so that the rules that apply to every
 * aggregate can find it by type (for example, architecture tests), without relying on names or
 * packages. A record already implements {@link #id()} through its {@code id} component.
 *
 * @param <I> type of the identifier of the aggregate
 */
public interface Aggregate<I extends Id> {

	/** Identity of the aggregate, which never changes during its lifetime. */
	I id();

	/**
	 * Version of the aggregate, used for optimistic locking, or {@code null} if it has never been
	 * stored: the domain carries it without comparing or incrementing it, and the write repositories
	 * check it when saving (ADR-0036). A record implements it through its {@code version} component.
	 */
	Version version();

}
