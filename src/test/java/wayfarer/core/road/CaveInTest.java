package wayfarer.core.road;

import org.junit.jupiter.api.Test;
import wayfarer.core.nav.Pos;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CaveInTest {
	private static final Pos BLOCK = new Pos(0, 0, 0);
	private static final Pos EAST = new Pos(1, 0, 0);

	private final TestGround ground = new TestGround(TestGround.STONE, 20);

	@Test
	void allTheGravelAboveComesDown() {
		ground.set(BLOCK.up(1), TestGround.GRAVEL).set(BLOCK.up(2), TestGround.GRAVEL).set(BLOCK.up(4), TestGround.GRAVEL);
		assertEquals(List.of(BLOCK.up(1), BLOCK.up(2)), dig(BLOCK).comesDown(), "up to the first block that stays");
	}

	@Test
	void gravelThatFloatsBesideItComesDownWithItsNeighbors() {
		ground.set(EAST, TestGround.GRAVEL).set(EAST.offset(1, 0, 0), TestGround.GRAVEL);
		assertEquals(List.of(), dig(BLOCK).comesDown(), "it lies on stone");
		ground.set(EAST.down(1), TestGround.AIR).set(EAST.offset(1, -1, 0), TestGround.LAVA);
		assertEquals(List.of(EAST, EAST.offset(1, 0, 0)), dig(BLOCK).comesDown(), "over air and over a fluid");
	}

	/** Everywhere else in this class the block is at the origin, where a place and the way to it from there are the same. */
	@Test
	void itIsTheSameFarFromTheOrigin() {
		Pos block = new Pos(12, 0, -12);
		Pos east = block.offset(1, 0, 0);
		ground.set(east, TestGround.GRAVEL).set(east.down(1), TestGround.AIR);
		assertEquals(List.of(east), dig(block).comesDown());
	}

	@Test
	void doesNotLookFarToTheSide() {
		Pos far = new Pos(20, 0, 0);
		ground.fill(EAST, far, TestGround.GRAVEL).fill(EAST.down(1), far.down(1), TestGround.AIR);
		List<Pos> comesDown = dig(BLOCK).comesDown();
		assertTrue(comesDown.contains(EAST.offset(4, 0, 0)), "in reach of the player");
		assertFalse(comesDown.contains(far));
	}

	@Test
	void nothingComesDownTwice() {
		ground.set(BLOCK.up(1), TestGround.GRAVEL);
		CaveIn caveIn = new CaveIn(ground, Set.of());
		caveIn.dig(BLOCK);
		assertEquals(List.of(), caveIn.dig(BLOCK.down(1)).comesDown());
		assertEquals(List.of(), new CaveIn(ground, Set.of(BLOCK.up(1))).dig(BLOCK).comesDown(), "gone before");
	}

	@Test
	void aFluidInOrOnAnySideOfTheBlockFlows() {
		assertFalse(dig(BLOCK).flows());
		List<Pos> places = List.of(BLOCK, BLOCK.up(1), BLOCK.down(1), EAST, new Pos(-1, 0, 0), new Pos(0, 0, 1), new Pos(0, 0, -1));
		for (Pos lava : places) {
			ground.set(lava, TestGround.LAVA);
			assertTrue(dig(BLOCK).flows(), "lava at " + lava);
			ground.set(lava, TestGround.STONE);
		}
	}

	@Test
	void aFluidOnOrBesideWhatComesDownFlowsButNotFromBelow() {
		ground.set(BLOCK.up(1), TestGround.GRAVEL);
		ground.set(BLOCK.up(2), TestGround.LAVA);
		assertTrue(dig(BLOCK).flows(), "on top of the gravel");
		ground.set(BLOCK.up(2), TestGround.STONE).set(EAST.up(1), TestGround.LAVA);
		assertTrue(dig(BLOCK).flows(), "beside the gravel");
		ground.set(EAST.up(1), TestGround.STONE).set(EAST, TestGround.GRAVEL).set(EAST.down(1), TestGround.LAVA);
		assertFalse(dig(BLOCK).flows(), "under gravel that comes down");
	}

	@Test
	void aBlockIsQuietWithoutAnythingLooseInOrAroundIt() {
		assertTrue(dig(BLOCK).quiet());
		ground.set(EAST, TestGround.GRAVEL);
		assertFalse(dig(BLOCK).quiet(), "beside gravel, although that stays");
		assertFalse(dig(EAST).quiet(), "gravel itself");
	}

	private CaveIn.Result dig(Pos block) {
		return new CaveIn(ground, Set.of()).dig(block);
	}
}
