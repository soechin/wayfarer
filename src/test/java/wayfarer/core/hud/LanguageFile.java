package wayfarer.core.hud;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

/** What a language file says, as the client shows it. Names that vanilla translates stay keys. */
public final class LanguageFile {
	private static final Path FOLDER = Path.of("src/main/resources/assets/wayfarer/lang");
	public static final LanguageFile ENGLISH = new LanguageFile(FOLDER.resolve("en_us.json"));

	private final Path file;
	final Map<String, String> texts;

	private LanguageFile(Path file) {
		this.file = file;
		try {
			texts = new Gson().fromJson(Files.readString(file), new TypeToken<TreeMap<String, String>>() { }.getType());
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	static List<LanguageFile> all() {
		try (Stream<Path> files = Files.list(FOLDER)) {
			return files.map(LanguageFile::new).toList();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	public String text(Phrase phrase) {
		Object[] args = phrase.args().stream().map(arg -> arg instanceof Phrase part ? text(part) : arg).toArray();
		return String.format(texts.getOrDefault(phrase.key(), phrase.key()), args);
	}

	@Override
	public String toString() {
		return file.getFileName().toString();
	}
}
