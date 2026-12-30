package wayfarer.notes;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import wayfarer.core.designs.DesignFile;
import wayfarer.core.designs.DesignPart;
import wayfarer.core.designs.DesignReport;
import wayfarer.core.designs.DesignReport.Listed;
import wayfarer.core.designs.Designs;
import wayfarer.core.designs.OwnDesign;
import wayfarer.core.designs.Unreadable;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ForeignText;
import wayfarer.core.result.ToolResult;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;

/**
 * The folder into which the user puts files with designs, together with the one into which {@link DesignWriter} puts those of the AI. Both are the same for all
 * worlds, and are only read here, anew for each call. Where a file is in both with the same name, that of the AI counts. The AI names a design as it was told,
 * and what it names is looked up among the files that are there: it never becomes a path. Links are passed over, because they lead elsewhere. It waits for the
 * disk, so it is not for the client thread.
 */
public final class DesignFolder {
	private static final Logger LOG = LoggerFactory.getLogger("wayfarer");
	private static final String ENDING = ".txt";
	/** Design choice: as much as an AI can write into a call ({@code McpServer.MAX_BODY}). The largest file of a whole school has 190,000 bytes. Cost: a larger one has to be divided. */
	static final int MAX_BYTES = 1 << 20;

	/**
	 * A part of a file.
	 *
	 * @param refusal why there is none to build, or null
	 * @param parts   how many the file has
	 * @param saved   whether the AI has written it
	 */
	public record Found(ToolResult refusal, DesignPart part, int parts, boolean saved) {
		private static Found none(ToolResult refusal) {
			return new Found(refusal, null, 0, false);
		}
	}

	/**
	 * What there is now.
	 *
	 * @param files where each file is
	 * @param saved the names of those that the AI has written
	 */
	private record Content(Designs names, Map<String, Path> files, Set<String> saved) {
	}

	private final Path folder;
	private final Path saved;

	/** @param game the folder of the game */
	public DesignFolder(Path game) {
		folder = game.resolve(Designs.FOLDER);
		saved = game.resolve(OwnDesign.FOLDER);
	}

	/** Makes the folder for the user, so that they find it. */
	public void make() {
		try {
			Files.createDirectories(folder);
		} catch (IOException e) {
			LOG.warn("Could not make the folder for designs", e);
		}
	}

	/**
	 * What the AI is told of the designs.
	 *
	 * @param name of a file or a folder, or null for all of them
	 * @param part of a file, or null for all of it
	 */
	public ToolResult read(String name, Integer part) {
		try {
			Content content = content();
			ToolResult refused = content.names().refusal(name, part);
			if (refused != null) return refused;
			if (name == null) return DesignReport.all(content.names(), listed(content, content.names().files()));
			List<String> inside = content.names().folders().get(name);
			if (inside != null) return DesignReport.folder(name, listed(content, inside));
			return read(name, part, content.files().get(name), content.saved().contains(name));
		} catch (IOException e) {
			return unreadable(e);
		}
	}

	private static ToolResult read(String name, Integer part, Path path, boolean saved) throws IOException {
		try {
			DesignFile file = DesignFile.read(text(path));
			if (part == null) return DesignReport.file(name, saved, file);
			ToolResult noPart = Designs.partRefusal(name, part, file.parts().size());
			return noPart != null ? noPart : DesignReport.part(name, saved, file, file.parts().get(part - 1));
		} catch (Unreadable e) {
			return e.error(name, saved);
		}
	}

	/**
	 * The part of a file that the AI wants to build.
	 *
	 * @param part null when it has not said which, which is enough for a file with a single one
	 */
	public Found find(String name, Integer part) {
		try {
			Content content = content();
			ToolResult refused = content.names().refusal(name);
			return refused != null ? Found.none(refused) : find(name, part, content.files().get(name), content.saved().contains(name));
		} catch (IOException e) {
			return Found.none(unreadable(e));
		}
	}

	private static Found find(String name, Integer part, Path path, boolean saved) throws IOException {
		try {
			List<DesignPart> parts = DesignFile.read(text(path)).parts();
			ToolResult noPart = Designs.partRefusal(name, part, parts.size());
			return noPart != null ? Found.none(noPart) : new Found(null, parts.get(part == null ? 0 : part - 1), parts.size(), saved);
		} catch (Unreadable e) {
			return Found.none(e.error(name, saved));
		}
	}

	private static ToolResult unreadable(IOException why) {
		LOG.warn("Could not read the designs", why);
		return ToolResult.error(ErrorCode.NOT_READ, "the folder with the designs cannot be read (" + why.getClass().getSimpleName() + ")");
	}

	/** One that cannot be read does not keep the AI from the others. */
	private static List<Listed> listed(Content content, List<String> names) throws IOException {
		List<Listed> files = new ArrayList<>();
		for (String name : names) {
			boolean saved = content.saved().contains(name);
			try {
				files.add(Listed.of(name, saved, text(content.files().get(name))));
			} catch (Unreadable e) {
				files.add(Listed.unreadable(name, saved, e));
			}
		}
		return files;
	}

	private static String text(Path file) throws IOException, Unreadable {
		if (Files.size(file) > MAX_BYTES) throw new Unreadable("it is larger than " + MAX_BYTES + " bytes", "divide it into several files");
		try {
			return Files.readString(file);
		} catch (CharacterCodingException _) {
			throw new Unreadable("it is not a text in UTF-8", "save it as plain text in UTF-8");
		}
	}

	/** A name is as {@link ForeignText#quotable} writes it, so that the AI can give back what it was told. */
	private Content content() throws IOException {
		Map<String, Path> files = new TreeMap<>();
		SortedSet<String> single = new TreeSet<>();
		SortedMap<String, List<String>> folders = new TreeMap<>();
		for (Path path : in(folder)) {
			String name = name(path);
			if (isDesign(path)) {
				files.put(name, path);
				single.add(name);
			} else if (Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS)) {
				List<String> inside = new ArrayList<>();
				for (Path file : in(path)) {
					if (!isDesign(file)) continue;
					files.put(name + "/" + name(file), file);
					inside.add(name + "/" + name(file));
				}
				if (!inside.isEmpty()) folders.put(name, inside);
			}
		}
		Set<String> own = new HashSet<>();
		for (Path path : in(saved)) {
			if (!isDesign(path)) continue;
			String name = name(path);
			files.put(name, path);
			single.add(name);
			folders.remove(name);
			own.add(name);
		}
		return new Content(new Designs(List.copyOf(single), folders), files, own);
	}

	private static String name(Path path) {
		return ForeignText.quotable(path.getFileName().toString());
	}

	/** Those whose name begins with a dot are none, such as those that macOS puts beside a file on some disks. */
	private static boolean isDesign(Path file) {
		String name = file.getFileName().toString();
		return name.toLowerCase(Locale.ROOT).endsWith(ENDING) && !name.startsWith(".") && Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS);
	}

	/** In the order of their names; nothing when there is no such folder. */
	private static List<Path> in(Path folder) throws IOException {
		try (Stream<Path> content = Files.list(folder)) {
			return content.sorted().toList();
		} catch (NoSuchFileException _) {
			return List.of();
		}
	}
}
