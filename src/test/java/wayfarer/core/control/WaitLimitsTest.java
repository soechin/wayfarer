package wayfarer.core.control;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WaitLimitsTest {
	private static final Path SCRIPT = Path.of("bin/wayfarer-claude");
	/** How long Claude Code waits for a tool, in milliseconds. */
	private static final Pattern WAIT = Pattern.compile("^export MCP_TOOL_TIMEOUT=(\\d+)$", Pattern.MULTILINE);

	@Test
	void theAiWaitsLongerThanTheLongestCallTakes() throws IOException {
		List<Integer> seconds = WAIT.matcher(Files.readString(SCRIPT)).results().map(found -> Integer.parseInt(found.group(1)) / 1000).toList();
		assertEquals(1, seconds.size(), "the script says it once");
		assertTrue(seconds.getFirst() > WaitLimits.LONGEST_CALL / WaitLimits.SECOND, seconds + " seconds");
	}
}
