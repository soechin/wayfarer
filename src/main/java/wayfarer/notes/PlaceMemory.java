package wayfarer.notes;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import wayfarer.core.places.UsedPlaces;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/**
 * The places that the player has used in one world, also after a restart. Nobody has to write them down, so the client thread says what has changed, and that
 * must not wait for the disk: everything is done on another thread, one after the other, in the order in which it was said. Every step reads the file, as in
 * {@link Notebook}.
 */
public final class PlaceMemory {
	private static final Logger LOG = LoggerFactory.getLogger("wayfarer");
	/** Writing changes what was read just before, and that of a world which the player has just left can still be going on when they are back in it. */
	private static final Object ONE_AT_A_TIME = new Object();

	private final PlacesFile file;
	private final Executor disk;
	private volatile UsedPlaces known = UsedPlaces.NONE;
	/** What was ordered last. */
	private CompletableFuture<?> last = CompletableFuture.completedFuture(null);

	/** @param disk runs what waits for the disk */
	public PlaceMemory(WorldFolder world, Executor disk) {
		file = new PlacesFile(world);
		this.disk = disk;
		change(places -> places);
	}

	/** What was in the file when something was done with it last, for those who cannot wait. */
	public UsedPlaces known() {
		return known;
	}

	/** Orders a change, and does not wait for it. */
	public void change(UnaryOperator<UsedPlaces> change) {
		order(() -> {
			apply(change);
			return null;
		});
	}

	/** Makes a reply of what is there once everything is done that was ordered before. It waits for the disk, so it is not for the client thread. */
	public ToolResult tell(Function<UsedPlaces, ToolResult> reply) throws InterruptedException, ExecutionException {
		return order(() -> read(reply)).get();
	}

	private synchronized <T> CompletableFuture<T> order(Supplier<T> task) {
		// Also when the one before it has failed.
		CompletableFuture<T> ordered = last.handleAsync((_, _) -> {
			synchronized (ONE_AT_A_TIME) {
				return task.get();
			}
		}, disk);
		last = ordered;
		return ordered;
	}

	private void apply(UnaryOperator<UsedPlaces> change) {
		try {
			UsedPlaces before = UsedPlaces.NONE;
			boolean damaged = false;
			try {
				before = file.read();
			} catch (WorldFile.Damaged _) {
				damaged = true;
			}
			known = change.apply(before);
			if (known.equals(before)) return;
			if (damaged) LOG.warn("The file with the used places is damaged; it is kept as {}", file.keepDamaged());
			file.save(known);
		} catch (IOException e) {
			LOG.warn("Could not remember the places that the player has used", e);
		}
	}

	private ToolResult read(Function<UsedPlaces, ToolResult> reply) {
		try {
			return reply.apply(file.read());
		} catch (WorldFile.Damaged e) {
			return ToolResult.error(ErrorCode.NOT_READ, "the file with the used places is damaged: " + e.getMessage(),
				"go on without it: it begins anew with the next place that you use, and a copy of it is kept");
		} catch (IOException e) {
			LOG.warn("Could not read the places that the player has used", e);
			return ToolResult.error(ErrorCode.NOT_READ, "the file with the used places cannot be read (" + e.getClass().getSimpleName() + ")",
				"go on without it: look into the chests with chest");
		}
	}
}
