package wayfarer.notes;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import wayfarer.core.notes.Notes;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.io.IOException;
import java.nio.file.Path;
import java.util.OptionalInt;

/**
 * The notes of one world, which the AI reads and writes. Every call reads the file, so that what is told is what a restart will find. It waits
 * for the disk, so it is not for the client thread.
 */
public final class Notebook {
	private static final Logger LOG = LoggerFactory.getLogger("wayfarer");
	/** Writing changes what was read just before, and the AI can send two calls at once. */
	private static final Object ONE_AT_A_TIME = new Object();

	private final NotesFile file;
	/** For the user, who may have to repair the file. */
	private final String where;

	private Notebook(Path place, String folder, String placeName) {
		file = new NotesFile(place, folder);
		where = folder + "/" + NotesFile.NAME + " in " + placeName;
	}

	/**
	 * The notes of a world on this computer. They are in its save folder, so that they are copied, backed up and deleted together with it.
	 *
	 * @param save the save folder of the world
	 */
	public static Notebook ofSave(Path save) {
		return new Notebook(save, "wayfarer", "the save folder of this world");
	}

	/**
	 * The notes of a world on a server. They are on this computer, too, and nobody else there can read them.
	 *
	 * @param game the folder of the game, which has the saves in it as well
	 * @param key  tells the world from others, see {@link wayfarer.core.notes.ServerKey}
	 */
	public static Notebook ofServer(Path game, String key) {
		return new Notebook(game, "wayfarer/notes/" + key, "the folder of the game");
	}

	/** All notes, for {@code read_notes}. */
	public ToolResult read() {
		synchronized (ONE_AT_A_TIME) {
			try {
				return ToolResult.ok(file.read().describe());
			} catch (NotesFile.Damaged e) {
				return damaged(e);
			} catch (IOException e) {
				return unreadable(e);
			}
		}
	}

	/** How many notes there are; empty when they cannot be read. */
	public OptionalInt count() {
		synchronized (ONE_AT_A_TIME) {
			try {
				return OptionalInt.of(file.read().count());
			} catch (NotesFile.Damaged | IOException _) {
				return OptionalInt.empty();
			}
		}
	}

	/**
	 * Writes, replaces or removes one note, for {@code write_note}. The reply has the text from before, so that nothing is lost by mistake.
	 *
	 * @param text null to remove the note
	 */
	public ToolResult write(String name, String text) {
		synchronized (ONE_AT_A_TIME) {
			Notes before = Notes.NONE;
			boolean damaged = false;
			try {
				before = file.read();
			} catch (NotesFile.Damaged e) {
				if (text == null) return damaged(e);
				damaged = true;
			} catch (IOException e) {
				return unreadable(e);
			}
			ToolResult refusal = before.refusal(name, text);
			if (refusal != null) return refusal;
			Notes after = before.with(name, text);
			try {
				String kept = damaged ? file.keepDamaged() : null;
				file.save(after);
				return ToolResult.ok(Kv.of("OK").put("name", name).put("removed", text == null ? true : null).put("n", after.count())
					.put("damaged", kept).quote("was", before.texts().get(name)));
			} catch (IOException e) {
				LOG.warn("Could not write the notes of the AI", e);
				return ToolResult.error(ErrorCode.NOT_SAVED, "the file with the notes cannot be written (" + e.getClass().getSimpleName() + ")");
			}
		}
	}

	private ToolResult damaged(NotesFile.Damaged why) {
		return ToolResult.error(ErrorCode.NOT_READ, "the file with the notes is damaged: " + why.getMessage(), "tell the user, who can repair "
			+ where + "; then go on: write_note with a text keeps a copy of it and begins a new one");
	}

	private static ToolResult unreadable(IOException why) {
		LOG.warn("Could not read the notes of the AI", why);
		return ToolResult.error(ErrorCode.NOT_READ, "the file with the notes cannot be read (" + why.getClass().getSimpleName() + ")",
			"go on without notes");
	}
}
