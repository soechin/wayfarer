package wayfarer.core.building;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class RememberedTest {
	@Test
	void aBuildingCanBeGoneOnWith() {
		Remembered remembered = Remembered.of(new Unfinished("minecraft:overworld", Blueprint.read("stone at=0..8,64,0").design(), Map.of("stone", 3)));
		assertNull(remembered.refusal());
		assertEquals("unfinished_build at=0..8,64,0 dim=minecraft:overworld missing=stone:1", remembered.line(_ -> 2));
	}

	@Test
	void withoutOneThereIsNoLine() {
		Remembered remembered = Remembered.of(null);
		assertEquals("ERR INVALID_ARGUMENT | no unfinished building is remembered in this world | hint=to begin one, call build with blocks", remembered.refusal().text());
		assertNull(remembered.line(_ -> 0));
	}

	@Test
	void oneThatCannotBeReadHasALineThatSaysSo() {
		Remembered remembered = Remembered.unreadable("the file is damaged", "tell the user");
		assertEquals("ERR NOT_READ | the file is damaged | hint=tell the user", remembered.refusal().text());
		assertEquals("unfinished_build unreadable=true", remembered.line(_ -> 0));
	}
}
