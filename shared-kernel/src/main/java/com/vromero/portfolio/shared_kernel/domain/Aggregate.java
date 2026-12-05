package com.vromero.portfolio.shared_kernel.domain;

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

}
