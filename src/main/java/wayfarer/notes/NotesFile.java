package wayfarer.notes;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import wayfarer.core.notes.Notes;
import wayfarer.core.result.ToolResult;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.CharacterCodingException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

/** The file with the notes of one world: a JSON object with the names and their texts. It is in a folder of its own. */
final class NotesFile {
	static final String NAME = "notes.json";
	/**
	 * Derived: a character has at most 4 bytes in UTF-8, and what JSON puts around a note is shorter than what {@link Notes#describe} does. So
	 * a larger file is none of ours, and it is not even read.
	 */
	private static final int MAX_BYTES = 4 * Notes.MAX_TOTAL;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

	/** There is a file, but not one that {@link #save} has written; the message says what is wrong with it. */
	static final class Damaged extends Exception {
		private static final long serialVersionUID = 1L;

		private Damaged(String message) {
			super(message);
		}
	}

	private final Path place;
	private final Path folder;
	private final Path file;

	/**
	 * @param place  a folder that is there
	 * @param folder where the file is from there; made when there is something to write
	 */
	NotesFile(Path place, String folder) {
		this.place = place;
		this.folder = place.resolve(folder);
		file = this.folder.resolve(NAME);
	}

	/** The notes; none when there is no file yet. */
	Notes read() throws IOException, Damaged {
		String json;
		try {
			if (Files.size(file) > MAX_BYTES) throw new Damaged("it is too large");
			json = Files.readString(file);
		} catch (NoSuchFileException _) {
			return Notes.NONE;
		} catch (CharacterCodingException _) {
			throw new Damaged("it is not a text");
		}
		return parse(json);
	}

	/**
	 * Holds what is read to the same rules as what the AI writes, because anybody can change the file, or give away a world with one. Nothing is
	 * skipped, such as a comment or the first of two notes with the same name: the next {@link #save} would remove it without telling.
	 */
	private static Notes parse(String json) throws Damaged {
		Notes notes = Notes.NONE;
		try (JsonReader in = new JsonReader(new StringReader(json))) {
			in.setStrictness(Strictness.STRICT);
			if (json.isBlank() || in.peek() != JsonToken.BEGIN_OBJECT) throw new Damaged("it has no names with texts");
			in.beginObject();
			while (in.hasNext()) {
				String name = in.nextName();
				if (notes.texts().containsKey(name)) throw new Damaged("it has more than one note " + name);
				JsonElement value = JsonParser.parseReader(in);
				if (!value.isJsonPrimitive()) throw new Damaged("it has something other than names with texts");
				String text = value.getAsString();
				ToolResult refusal = notes.refusal(name, text);
				if (refusal != null) throw new Damaged(refusal.reason());
				notes = notes.with(name, text);
			}
			in.endObject();
			// Fails when there is more after the end.
			in.peek();
		} catch (IOException | JsonParseException _) {
			throw new Damaged("it is not JSON");
		}
		return notes;
	}

	/**
	 * Replaces the file in one step, so that after a crash there is either the old one or the new one. {@code SYNC} is what vanilla writes the
	 * files of a world with ({@code NbtIo.SYNC_OUTPUT_OPTIONS}): otherwise the new name could be on the disk before the text is.
	 */
	void save(Notes notes) throws IOException {
		// Not the place itself: when the save folder of a world is gone, the world has been deleted.
		Path made = place;
		for (Path part : place.relativize(folder)) {
			made = made.resolve(part);
			if (!Files.isDirectory(made)) Files.createDirectory(made);
		}
		Path unfinished = folder.resolve(NAME + ".tmp");
		Files.writeString(unfinished, GSON.toJson(notes.texts()), StandardOpenOption.SYNC, StandardOpenOption.WRITE, StandardOpenOption.CREATE,
			StandardOpenOption.TRUNCATE_EXISTING);
		Files.move(unfinished, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
	}

	/** Keeps a damaged file next to the one that will replace it, and returns the name of the copy. */
	String keepDamaged() throws IOException {
		for (int i = 1; ; i++) {
			String copy = "notes-damaged-" + i + ".json";
			try {
				Files.copy(file, folder.resolve(copy));
				return copy;
			} catch (FileAlreadyExistsException _) {
				// It is from another time.
			}
		}
	}
}
