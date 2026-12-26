package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.building.BlockLines.Block;
import wayfarer.core.nav.Pos;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BlockLinesTest {
	@Test
	void thereIsALineForEachKindAndReason() {
		assertEquals(List.of("stone n=2 at=1..2,64,0", "stone at=5,64,0 why=\"dirt is there\"", "glass at=6,64,0 why=\"dirt is there\""),
			BlockLines.of(List.of(new Block(new Pos(2, 64, 0), "stone", null), new Block(new Pos(5, 64, 0), "stone", "dirt is there"),
				new Block(new Pos(6, 64, 0), "glass", "dirt is there"), new Block(new Pos(1, 64, 0), "stone", null))));
	}

	@Test
	void aLongLineIsCutAndSaysSo() {
		List<Block> apart = new ArrayList<>();
		for (int i = 0; i < 6; i++) apart.add(new Block(new Pos(2 * i, 64, 0), "stone", "x"));
		assertEquals(List.of("stone n=6 at=0,64,0;2,64,0;4,64,0;6,64,0;8,64,0;10,64,0 why=\"x\""), BlockLines.of(apart));
		apart.add(new Block(new Pos(20, 60, 0), "stone", "x"));
		assertEquals(List.of("stone n=7 at=20,60,0;0,64,0;2,64,0;4,64,0;6,64,0;8,64,0 cut=true why=\"x\""), BlockLines.of(apart));
	}
}
