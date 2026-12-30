package wayfarer.notes;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.CharacterCodingException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

/**
 * A file that the mod keeps for a world: a JSON object, which anybody can change by hand.
 *
 * @param <T> what is in it
 */
abstract class WorldFile<T> {
	private static final String ENDING = ".json";
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

	/** There is a file, but not one that {@link #save} has written; the message says what is wrong with it. */
	static final class Damaged extends Exception {
		private static final long serialVersionUID = 1L;

		Damaged(String message) {
			super(message);
		}
	}

	private final WorldFolder world;
	private final String name;
	private final Path folder;
	private final Path file;
	private final int maxBytes;
	private final T nothing;

	/**
	 * @param name     without the ending
	 * @param maxBytes a larger file is none of ours, and it is not even read
	 * @param nothing  what is in it when there is no file yet
	 */
	WorldFile(WorldFolder world, String name, int maxBytes, T nothing) {
		this.world = world;
		this.name = name;
		this.maxBytes = maxBytes;
		this.nothing = nothing;
		folder = world.place().resolve(world.folder());
		file = folder.resolve(name + ENDING);
	}

	/** Where it is, in words for the user. */
	final String where() {
		return world.where(name + ENDING);
	}

	/**
	 * Makes something of the names and values. Nothing may be skipped, such as the first of two with the same name: the next {@link #save} would
	 * remove it without telling.
	 *
	 * @param in between the beginning and the end of the object
	 */
	abstract T parse(JsonReader in) throws IOException, Damaged;

	/** The other way round: something that Gson makes a JSON object of. */
	abstract Object json(T content);

	final T read() throws IOException, Damaged {
		String json;
		try {
			if (Files.size(file) > maxBytes) throw new Damaged("it is too large");
			json = Files.readString(file);
		} catch (NoSuchFileException _) {
			return nothing;
		} catch (CharacterCodingException _) {
			throw new Damaged("it is not a text");
		}
		return parse(json);
	}

	private T parse(String json) throws Damaged {
		try (JsonReader in = new JsonReader(new StringReader(json))) {
			in.setStrictness(Strictness.STRICT);
			if (json.isBlank() || in.peek() != JsonToken.BEGIN_OBJECT) throw new Damaged("it has no names with texts");
			in.beginObject();
			T content = parse(in);
			in.endObject();
			// Fails when there is more after the end.
			in.peek();
			return content;
		} catch (IOException | JsonParseException _) {
			throw new Damaged("it is not JSON");
		}
	}

	final void save(T content) throws IOException {
		// Not the place itself: when the save folder of a world is gone, the world has been deleted.
		Path made = world.place();
		for (Path part : made.relativize(folder)) {
			made = made.resolve(part);
			if (!Files.isDirectory(made)) Files.createDirectory(made);
		}
		replace(file, GSON.toJson(json(content)));
	}

	/**
	 * Replaces the file in one step, so that after a crash there is either the old one or the new one. {@code SYNC} is what vanilla writes the
	 * files of a world with ({@code NbtIo.SYNC_OUTPUT_OPTIONS}): otherwise the new name could be on the disk before the text is.
	 */
	static void replace(Path file, String text) throws IOException {
		Path unfinished = file.resolveSibling(file.getFileName() + ".tmp");
		Files.writeString(unfinished, text, StandardOpenOption.SYNC, StandardOpenOption.WRITE, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
		Files.move(unfinished, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
	}

	final void delete() throws IOException {
		Files.deleteIfExists(file);
	}

	/** Keeps a damaged file next to the one that will replace it, and returns the name of the copy. */
	final String keepDamaged() throws IOException {
		for (int i = 1; ; i++) {
			String copy = name + "-damaged-" + i + ENDING;
			try {
				Files.copy(file, folder.resolve(copy));
				return copy;
			} catch (FileAlreadyExistsException _) {
				// It is from another time.
			}
		}
	}
}
