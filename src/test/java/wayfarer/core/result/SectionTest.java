package wayfarer.core.result;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SectionTest {
	@Test
	void eachThingGetsALineBelowTheHead() {
		assertEquals("mobs r=16\n- pig\n- cow n=2", Section.of(Kv.of("mobs").put("r", 16), List.of("pig", "cow n=2")));
	}
}
