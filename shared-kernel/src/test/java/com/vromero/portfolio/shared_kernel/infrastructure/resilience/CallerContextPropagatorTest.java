package com.vromero.portfolio.shared_kernel.infrastructure.resilience;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import io.github.resilience4j.core.ContextAwareScheduledThreadPoolExecutor;
import io.micrometer.context.ContextRegistry;

class CallerContextPropagatorTest {

	private static final String CONTEXT_KEY = CallerContextPropagatorTest.class.getName();

	/** Part of the context of a thread, as the security context and the trace are. */
	private final ThreadLocal<String> user = new ThreadLocal<>();

	/** The threads of Resilience4j: only one, so that every task runs in the same thread. */
	private final ScheduledExecutorService threads = ContextAwareScheduledThreadPoolExecutor.newScheduledThreadPool()
			.corePoolSize(1)
			.contextPropagators(new CallerContextPropagator())
			.build();

	@BeforeEach
	void registerTheContext() {
		ContextRegistry.getInstance().registerThreadLocalAccessor(CONTEXT_KEY, user);
	}

	@AfterEach
	void removeTheContext() {
		threads.shutdownNow();
		user.remove();
		ContextRegistry.getInstance().removeThreadLocalAccessor(CONTEXT_KEY);
	}

	@Test
	void keepsTheContextOfTheCallerInTheThreadsOfResilience4j() throws Exception {
		// Given a caller with a context
		user.set("alice");

		// When a thread of Resilience4j runs a task of the caller
		String userOfTheTask = threads.schedule(user::get, 0, TimeUnit.MILLISECONDS).get(5, TimeUnit.SECONDS);

		// Then the task has the context of the caller
		assertThat(userOfTheTask).isEqualTo("alice");
	}

	@Test
	void leavesNoContextInTheThreadOnceTheTaskEnds() throws Exception {
		// Given a thread of Resilience4j that has run a task of a caller with a context
		user.set("alice");
		threads.schedule(user::get, 0, TimeUnit.MILLISECONDS).get(5, TimeUnit.SECONDS);

		// When the same thread runs a task of a caller without a context
		user.remove();
		String userOfTheTask = threads.schedule(user::get, 0, TimeUnit.MILLISECONDS).get(5, TimeUnit.SECONDS);

		// Then the task does not have the context of the first caller
		assertThat(userOfTheTask).isNull();
	}

}
