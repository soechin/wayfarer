package wayfarer.notes;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import wayfarer.core.notes.Notes;
import wayfarer.core.result.ToolResult;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

/**
 * The file with the notes of one world: a JSON object with the names and their texts. It is in a folder of its own in the save folder of the
 * world, so that it is copied, backed up and deleted together with it, and nothing is written anywhere else.
 */
final class NotesFile {
	static final String FOLDER = "wayfarer";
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

	private final Path folder;
	private final Path file;

	/** @param world the save folder of the world */
	NotesFile(Path world) {
		folder = world.resolve(FOLDER);
		file = folder.resolve(NAME);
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

	/** Holds what is read to the same rules as what the AI writes, because anybody can change the file, or give away a world with one. */
	private static Notes parse(String json) throws Damaged {
		JsonElement root;
		try {
			root = JsonParser.parseString(json);
		} catch (JsonParseException _) {
			throw new Damaged("it is not JSON");
		}
		if (!root.isJsonObject()) throw new Damaged("it has no names with texts");
		Notes notes = Notes.NONE;
		for (var entry : root.getAsJsonObject().entrySet()) {
			if (!entry.getValue().isJsonPrimitive()) throw new Damaged("it has something other than names with texts");
			String text = entry.getValue().getAsString();
			ToolResult refusal = notes.refusal(entry.getKey(), text);
			if (refusal != null) throw new Damaged(refusal.reason());
			notes = notes.with(entry.getKey(), text);
		}
		return notes;
	}

	/**
	 * Replaces the file in one step, so that after a crash there is either the old one or the new one. {@code SYNC} is what vanilla writes the
	 * files of a world with ({@code NbtIo.SYNC_OUTPUT_OPTIONS}): otherwise the new name could be on the disk before the text is.
	 */
	void save(Notes notes) throws IOException {
		// Not the folder of the world: when that is gone, the world has been deleted.
		if (!Files.isDirectory(folder)) Files.createDirectory(folder);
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
