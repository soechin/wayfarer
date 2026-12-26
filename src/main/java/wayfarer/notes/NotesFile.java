package wayfarer.notes;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.stream.JsonReader;
import wayfarer.core.notes.Notes;
import wayfarer.core.result.ToolResult;

import java.io.IOException;

/** The file with the notes of one world: a JSON object with the names and their texts. */
final class NotesFile extends WorldFile<Notes> {
	/** Derived: a character has at most 4 bytes in UTF-8, and what JSON puts around a note is shorter than what {@link Notes#describe} does. */
	private static final int MAX_BYTES = 4 * Notes.MAX_TOTAL;

	NotesFile(WorldFolder world) {
		super(world, "notes", MAX_BYTES, Notes.NONE);
	}

	/** Holds what is read to the same rules as what the AI writes, because anybody can change the file, or give away a world with one. */
	@Override
	Notes parse(JsonReader in) throws IOException, Damaged {
		Notes notes = Notes.NONE;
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
		return notes;
	}

	@Override
	Object json(Notes notes) {
		return notes.texts();
	}
}
