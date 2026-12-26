package wayfarer.gametest;

import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Lets only so many test games run on this computer at the same time, whichever checkout they belong to: before Minecraft loads, a game takes one
 * of the places or waits for one. A place is the lock on a file, which the system takes back when the game ends, also when it crashes or is killed.
 */
public final class TestGames implements PreLaunchEntrypoint {
	private static final Logger LOGGER = LoggerFactory.getLogger("wayfarer-gametest");
	private static final Path PLACES = Path.of(System.getProperty("wayfarer.test.places"));
	private static final int MOST = Integer.getInteger("wayfarer.test.games");
	/** Design choice: a game runs for a minute or more. Cost: a place stays empty for up to a second. */
	private static final long LOOK_EVERY_MS = 1000;

	/** Behind the text in the file, because on Windows nobody else can read what is locked. */
	private static final long LOCKED_BYTE = Long.MAX_VALUE - 1;

	/** The files of all places. They stay open until the game ends, because closing one gives its place back. */
	private static final List<FileChannel> FILES = new ArrayList<>();

	@Override
	public void onPreLaunch() {
		try {
			Files.createDirectories(PLACES);
			for (int i = 1; i <= MOST; i++) FILES.add(FileChannel.open(file(i), StandardOpenOption.CREATE, StandardOpenOption.WRITE));
			String told = "";
			while (!takesAPlace()) {
				String running = running();
				if (!running.equals(told)) LOGGER.info("Waiting, because {} test games run on this computer already, in {}", MOST, running);
				told = running;
				Thread.sleep(LOOK_EVERY_MS);
			}
		} catch (IOException e) {
			throw new UncheckedIOException("cannot take a place in " + PLACES, e);
		} catch (InterruptedException e) {
			throw new IllegalStateException("interrupted while waiting for a place", e);
		}
		if (SharedTests.anyLeft()) return;
		LOGGER.info("The other games have taken all tests meanwhile");
		System.exit(0);
	}

	private static boolean takesAPlace() throws IOException {
		for (int i = 0; i < MOST; i++) {
			if (takes(FILES.get(i))) return true;
		}
		return false;
	}

	private static boolean takes(FileChannel place) throws IOException {
		if (place.tryLock(LOCKED_BYTE, 1, false) == null) return false;
		place.truncate(0);
		place.write(ByteBuffer.wrap(Path.of("").toAbsolutePath().toString().getBytes()));
		return true;
	}

	/** The folders of the games that have the places. */
	private static String running() throws IOException {
		List<String> folders = new ArrayList<>();
		for (int i = 1; i <= MOST; i++) folders.add(Files.readString(file(i)));
		return String.join(", ", folders);
	}

	private static Path file(int place) {
		return PLACES.resolve("game-" + place);
	}
}
