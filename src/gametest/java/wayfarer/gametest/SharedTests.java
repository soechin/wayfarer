package wayfarer.gametest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Which game tests this game runs. Several games go through the same list at the same time, and each takes the next test that no other one has
 * taken, so they are done at about the same time however long a test takes. After a test has failed, the other games still run the rest.
 */
public final class SharedTests {
	private static final Logger LOGGER = LoggerFactory.getLogger("wayfarer-gametest");
	/** Holds an empty file for each test that a game has taken; build.gradle empties it before the games start. */
	private static final Path TAKEN = Path.of(System.getProperty("wayfarer.test.taken"));
	/** The tests to run: all, or those chosen with -Ptests. */
	private static final List<String> CHOSEN = List.of(System.getProperty("wayfarer.test.chosen").split(","));

	private SharedTests() {
	}

	/** Whether there is a test that no game has taken yet. */
	static boolean anyLeft() {
		return CHOSEN.stream().anyMatch(test -> Files.notExists(TAKEN.resolve(test)));
	}

	/** Whether this game is to run that test; from then on, no other one does. */
	public static boolean takes(String test) {
		if (!CHOSEN.contains(test)) return false;
		try {
			Files.createDirectories(TAKEN);
			Files.createFile(TAKEN.resolve(test));
		} catch (FileAlreadyExistsException _) {
			return false;
		} catch (IOException e) {
			throw new UncheckedIOException("cannot take " + test, e);
		}
		LOGGER.info("Running {}", test);
		return true;
	}
}
