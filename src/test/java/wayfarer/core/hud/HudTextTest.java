package wayfarer.core.hud;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import wayfarer.core.control.Notice;
import wayfarer.core.result.ErrorCode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class HudTextTest {
	private static final Path TOOLS = Path.of("src/client/java/wayfarer/client/tools");
	private static final Pattern REGISTERED = Pattern.compile("registry\\.register\\(\"(\\w+)\"");
	private static final Pattern PLACE = Pattern.compile("%(?:(\\d+)\\$)?s");

	static List<LanguageFile> languages() {
		return LanguageFile.all();
	}

	@ParameterizedTest
	@MethodSource("languages")
	void everyLanguageHasTheSameTextsAsEnglish(LanguageFile language) {
		assertEquals(LanguageFile.ENGLISH.texts.keySet(), language.texts.keySet());
	}

	@ParameterizedTest
	@MethodSource("languages")
	void theirTextsHaveTheSamePlaces(LanguageFile language) {
		LanguageFile.ENGLISH.texts.forEach((key, text) -> assertEquals(places(text), places(language.texts.get(key)), key));
	}

	@Test
	void thereIsATextForEverythingThatTheLineSays() {
		assertEquals(keys(Stream.of(HudText.values()).map(HudText::of)), written("hud."));
	}

	@Test
	void thereIsATextForEveryToolAndNoOther() throws IOException {
		Set<String> tools = new TreeSet<>();
		try (Stream<Path> files = Files.list(TOOLS)) {
			for (Path file : files.toList()) REGISTERED.matcher(Files.readString(file)).results().map(match -> match.group(1)).forEach(tools::add);
		}
		assertFalse(tools.isEmpty());
		assertEquals(keys(tools.stream().map(HudText::tool)), written("tool."));
	}

	@Test
	void thereIsATextForEveryErrorThatIsShown() {
		assertEquals(keys(Stream.of(ErrorCode.values()).filter(HudTextTest::isShown).map(HudText::error)), written("error."));
	}

	@Test
	void severalThingsAreListed() {
		assertEquals("a", LanguageFile.ENGLISH.text(HudText.all(List.of(new Phrase("a")))));
		assertEquals("a, b, c", LanguageFile.ENGLISH.text(HudText.all(List.of(new Phrase("a"), new Phrase("b"), new Phrase("c")))));
	}

	private static boolean isShown(ErrorCode error) {
		Notice notice = new Notice();
		notice.failed("goto", error);
		return notice.failure() != null;
	}

	private static Set<String> keys(Stream<Phrase> phrases) {
		return phrases.map(Phrase::key).collect(Collectors.toCollection(TreeSet::new));
	}

	private static Set<String> written(String kind) {
		return LanguageFile.ENGLISH.texts.keySet().stream().filter(key -> key.startsWith(kind)).collect(Collectors.toCollection(TreeSet::new));
	}

	/** The numbers of the places, which are counted from 1 where the text does not tell them. */
	private static List<Integer> places(String text) {
		List<MatchResult> found = PLACE.matcher(text).results().toList();
		return Stream.iterate(0, i -> i < found.size(), i -> i + 1).map(i -> found.get(i).group(1) == null ? i + 1 : Integer.parseInt(found.get(i).group(1)))
			.sorted().toList();
	}
}
