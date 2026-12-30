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
 * Writes and deletes the designs of the AI, each a file of its own, where {@link DesignFolder} finds them. The folder is the same for all worlds, and nothing
 * else is changed: the folder of the user stays as it is. It waits for the disk, so it is not for the client thread.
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
	 * Writes the text as it is. It fits into a file that can be read again ({@link DesignFolder#MAX_BYTES}), because it came in a request that is no larger.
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
				return failed("written", e, "without saving it");
			}
			return design.written(isThere);
		}
	}

	/** Deletes the one with this name for good. A design of the user stays, whatever it is called. */
	public ToolResult remove(String name) {
		ToolResult refused = OwnDesign.nameRefusal(name);
		if (refused != null) return refused;
		synchronized (ONE_AT_A_TIME) {
			try {
				return Files.deleteIfExists(folder.resolve(name)) ? OwnDesign.removed(name) : OwnDesign.absent(name);
			} catch (IOException e) {
				return failed("deleted", e, "and leave it there");
			}
		}
	}

	private static ToolResult failed(String done, IOException why, String otherwise) {
		LOG.warn("A design of the AI could not be {}", done, why);
		return ToolResult.error(ErrorCode.NOT_SAVED, "the file with the design cannot be " + done + " (" + why.getClass().getSimpleName() + ")",
			"call write_design again; when that fails too, go on " + otherwise);
	}
}
