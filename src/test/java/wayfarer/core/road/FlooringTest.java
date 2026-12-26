package wayfarer.core.road;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FlooringTest {
	private static final int SIZE = 5;
	/** A block of the ground that is gone. */
	private static final Pos HOLE = new Pos(0, 0, 0);
	private static final Pos BELOW = HOLE.down(1);
	private static final Pos BESIDE = HOLE.beside().getFirst();

	private final TestGround ground = TestGround.flat(SIZE).fill(new Pos(-SIZE, -9, -SIZE), new Pos(SIZE, -1, SIZE), TestGround.STONE).set(HOLE, TestGround.AIR);
	private final Map<Pos, String> ids = new HashMap<>();

	@Test
	void onTheGroundTheSameAsBelowComesFirst() {
		ids.put(BELOW, "deepslate");
		ids.put(BESIDE, "diorite");
		check("cobbled_deepslate", "cobblestone", "diorite", "dirt", "cobbled_deepslate");
	}

	@Test
	void thenTheSameAsBeside() {
		ids.put(BELOW, "deepslate");
		ids.put(BESIDE, "grass_block");
		check("dirt", "cobblestone", "diorite", "dirt");
	}

	@Test
	void thenAnyNaturalOne() {
		ids.put(BELOW, "coal_ore");
		check("tuff", "cobblestone", "cobbled_deepslate", "tuff");
	}

	@Test
	void thenWhatIsLeft() {
		check("cobblestone", "cobblestone", "oak_planks");
	}

	@Test
	void withoutAFittingBlockThereIsNone() {
		check(null, "oak_planks", "gravel");
	}

	@Test
	void overADeepDropTheFirstOfAllIsPlaced() {
		ids.put(BESIDE, "dirt");
		ground.fill(HOLE.down(4), HOLE, TestGround.AIR);
		check("cobblestone", "dirt", "cobblestone");
	}

	/** One block less deep, as far as a player drops without harm. */
	@Test
	void overAPitItIsAsOnTheGround() {
		ids.put(BESIDE, "dirt");
		ground.fill(HOLE.down(2), HOLE, TestGround.AIR);
		check("dirt", "dirt", "cobblestone");
	}

	@Test
	void overLavaTheFirstOfAllIsPlaced() {
		ids.put(BESIDE, "netherrack");
		ground.set(BELOW, TestGround.LAVA);
		check("cobblestone", "netherrack", "cobblestone");
	}

	@Test
	void overWaterTheFirstOfAllIsPlaced() {
		ids.put(BESIDE, "dirt");
		ground.set(BELOW, TestGround.WATER);
		check("cobblestone", "dirt", "cobblestone");
	}

	private void check(String expected, String... carried) {
		assertEquals(Optional.ofNullable(expected), Flooring.block(ground, HOLE, pos -> ids.getOrDefault(pos, "bedrock"), List.of(carried)::contains));
	}
}
