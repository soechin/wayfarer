package wayfarer.notes;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import wayfarer.core.designs.OwnDesign;
import wayfarer.core.designs.Unreadable;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;

/**
 * Writes the designs of the AI, each into a file of its own, where {@link DesignFolder} finds them. The folder is the same for all worlds, and nothing else
 * is written: the folder of the user stays as it is. It waits for the disk, so it is not for the client thread.
 */
public final class DesignWriter {
	private static final Logger LOG = LoggerFactory.getLogger("wayfarer");
	/** It looks whether there is a file before it writes one, and the AI can send two calls at once. */
	private static final Object ONE_AT_A_TIME = new Object();

	private final Path folder;

	/** @param game the folder of the game */
	public DesignWriter(Path game) {
		folder = game.resolve(OwnDesign.FOLDER);
	}

	/**
	 * Writes the text as it is, for {@code write_design}, so that the user finds in the file what the AI has written. It fits into one that can be read again
	 * ({@link DesignFolder#MAX_BYTES}), because it came in a request that is no larger.
	 *
	 * @param replace whether it may take the place of a file that is there
	 */
	public ToolResult write(String name, String text, boolean replace) {
		ToolResult refused = OwnDesign.nameRefusal(name);
		if (refused != null) return refused;
		OwnDesign design;
		try {
			design = OwnDesign.read(name, text);
		} catch (Unreadable e) {
			return e.refusal();
		}
		Path file = folder.resolve(name);
		synchronized (ONE_AT_A_TIME) {
			boolean isThere = Files.exists(file, LinkOption.NOFOLLOW_LINKS);
			if (isThere && !replace) return design.taken();
			try {
				Files.createDirectories(folder);
				WorldFile.replace(file, text + "\n");
			} catch (IOException e) {
				LOG.warn("Could not write a design of the AI", e);
				return ToolResult.error(ErrorCode.NOT_SAVED, "the file with the design cannot be written (" + e.getClass().getSimpleName() + ")",
					"call write_design again; when that fails too, go on without saving it");
			}
			return design.written(isThere);
		}
	}
}
