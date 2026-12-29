package com.vromero.portfolio.order_service.order.infrastructure.resilience;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Supplier;

import io.github.resilience4j.core.ContextPropagator;
import io.micrometer.context.ContextSnapshot;
import io.micrometer.context.ContextSnapshot.Scope;
import io.micrometer.context.ContextSnapshotFactory;

/**
 * Keeps the context of the caller, its security context (the access token) and its trace, in the threads of
 * Resilience4j, which are the ones that make a call again. It is the same context that Spring Boot keeps in
 * its tasks ({@code spring.task.execution.propagate-context}).
 * <p>
 * Resilience4j creates it, from {@code resilience4j.scheduled.executor.context-propagators}.
 */
public class CallerContextPropagator implements ContextPropagator<ContextSnapshot> {

	private static final ContextSnapshotFactory CONTEXTS = ContextSnapshotFactory.builder().build();

	/** What has to be undone in the thread once the call has been made. */
	private final ThreadLocal<Scope> scope = new ThreadLocal<>();

	@Override
	public Supplier<Optional<ContextSnapshot>> retrieve() {
		return () -> Optional.of(CONTEXTS.captureAll());
	}

	@Override
	public Consumer<Optional<ContextSnapshot>> copy() {
		return context -> context.ifPresent(captured -> scope.set(captured.setThreadLocals()));
	}

	@Override
	public Consumer<Optional<ContextSnapshot>> clear() {
		return context -> {
			Scope opened = scope.get();
			if (opened != null) {
				scope.remove();
				opened.close();
			}
		};
	}

}
