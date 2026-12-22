package wayfarer.core.control;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

class HandoffTest {
	/** Long enough for any test here to end before. */
	private static final long LONG_MS = 10_000;

	@Test
	void answersWhatTheTaskReturns() throws Exception {
		assertEquals("done", Handoff.call(Runnable::run, () -> "done", LONG_MS));
	}

	@Test
	void throwsWhatTheTaskThrows() {
		assertThrows(IllegalStateException.class, () -> Handoff.call(Runnable::run, () -> {
			throw new IllegalStateException();
		}, LONG_MS));
	}

	@Test
	void aTaskThatDidNotStartInTimeNeverRuns() {
		List<Runnable> waiting = new ArrayList<>();
		CompletableFuture<Void> ran = new CompletableFuture<>();
		assertThrows(TimeoutException.class, () -> Handoff.call(waiting::add, () -> ran.complete(null), 1));
		waiting.forEach(Runnable::run);
		assertFalse(ran.isDone());
	}

	@Test
	void aTaskThatStartedInTimeIsWaitedFor() throws Exception {
		CountDownLatch started = new CountDownLatch(1);
		String answer = Handoff.call(task -> {
			Thread.ofPlatform().daemon().start(task);
			awaitQuietly(started);
		}, () -> {
			started.countDown();
			// Far longer than the time the task had to start.
			sleepQuietly(100);
			return "done";
		}, 1);
		assertEquals("done", answer);
	}

	private static void awaitQuietly(CountDownLatch latch) {
		try {
			latch.await(LONG_MS, TimeUnit.MILLISECONDS);
		} catch (InterruptedException e) {
			throw new IllegalStateException(e);
		}
	}

	private static void sleepQuietly(long ms) {
		try {
			Thread.sleep(ms);
		} catch (InterruptedException e) {
			throw new IllegalStateException(e);
		}
	}
}
