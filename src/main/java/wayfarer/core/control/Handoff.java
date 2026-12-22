package wayfarer.core.control;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

/** Hands work to another thread and waits for what comes of it. */
public final class Handoff {
	private Handoff() {
	}

	/**
	 * Runs {@code task} on {@code executor} and answers what it returns. A task that has not started in time never runs. One
	 * that has started is waited for to its end: otherwise what it did, such as starting a walk, would go on unnoticed.
	 *
	 * @throws TimeoutException if the task did not start within {@code timeoutMs}
	 */
	public static <T> T call(Executor executor, Supplier<T> task, long timeoutMs) throws Exception {
		AtomicBoolean decided = new AtomicBoolean();
		CompletableFuture<T> result = CompletableFuture.supplyAsync(() -> decided.compareAndSet(false, true) ? task.get() : null, executor);
		try {
			return await(result, timeoutMs);
		} catch (TimeoutException e) {
			if (decided.compareAndSet(false, true)) throw e;
			return await(result, Long.MAX_VALUE);
		}
	}

	/** Waits for the result; what went wrong on the other thread is thrown as it was there. */
	public static <T> T await(Future<T> result, long timeoutMs) throws Exception {
		try {
			return result.get(timeoutMs, TimeUnit.MILLISECONDS);
		} catch (ExecutionException e) {
			if (e.getCause() instanceof Exception cause) throw cause;
			throw e;
		}
	}
}
