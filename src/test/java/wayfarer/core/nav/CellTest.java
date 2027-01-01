package wayfarer.core.nav;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CellTest {
	@Test
	void fullBlocksAreSolidAndEmptyOnesOpen() {
		assertEquals(Cell.SOLID, Cell.of("stone", false, false, 1));
		assertEquals(Cell.OPEN, Cell.of("air", false, true, 0));
		assertEquals(Cell.OPEN, Cell.of("short_grass", false, true, 0));
	}

	@Test
	void partialBlocksWithAFlatTopAreFloors() {
		assertEquals(Cell.floor(0.5), Cell.of("oak_slab", false, false, 0.5));
	}

	@Test
	void farmlandIsAFloorOfItsOwn() {
		assertEquals(Cell.Kind.FARMLAND, Cell.of("farmland", false, false, 0.9375).kind());
	}

	@Test
	void liquidsAndBlocksWithoutAFlatTopAreAvoided() {
		assertEquals(Cell.AVOID, Cell.of("chest", false, false, 0));
		assertEquals(Cell.WATER, Cell.of("water", true, true, 0));
		assertEquals(Cell.WATER, Cell.of("seagrass", true, true, 0), "with a plant in it");
		assertEquals(Cell.BUBBLES, Cell.of("bubble_column", true, true, 0));
		assertFalse(Cell.BUBBLES.isWater(), "no route leads through it");
		assertEquals(Cell.AVOID, Cell.of("oak_slab", true, false, 0.5), "waterlogged");
	}

	/** Mangrove roots, for example, or a slab in the upper half. */
	@Test
	void waterInABlockWithAFullTopStaysBelowTheFeet() {
		assertEquals(Cell.SOLID, Cell.of("mangrove_roots", true, false, 1));
		assertEquals(Cell.AVOID, Cell.of("shulker_box", true, false, 1.5), "higher than the block");
	}

	@Test
	void aFloorIsNoDeeperThanAStep() {
		for (Cell floor : new Cell[] {Cell.SOLID, Cell.floor(0.5), Cell.stairs(1, 0), new Cell(Cell.Kind.FARMLAND, 0.9375, 0, 0)}) assertTrue(floor.isFloor(), floor.toString());
		for (Cell none : new Cell[] {Cell.OPEN, Cell.AVOID, Cell.HARMFUL, Cell.floor(0.25)}) assertFalse(none.isFloor(), none.toString());
	}

	@Test
	void whatNobodyGetsThroughOrOntoAnyLowerClosesAsFull() {
		assertTrue(Cell.SOLID.closesAsFull());
		assertTrue(Cell.of("hopper", false, false, 0).closesAsFull());
		assertTrue(Cell.trapdoor(1, 0, 1).closesAsFull());
		assertFalse(Cell.of("stone_slab", false, false, 0.5).closesAsFull());
		assertFalse(Cell.stairs(1, 0).closesAsFull());
		assertFalse(Cell.OPEN.closesAsFull());
		assertFalse(Cell.WATER.closesAsFull());
		assertFalse(Cell.doorway(1, 0).closesAsFull());
	}

	@Test
	void aClosedTrapdoorIsAFloorWithAHinge() {
		for (Cell trapdoor : List.of(Cell.trapdoor(1, 0, -1), Cell.trapdoor(Cell.LEAF, 1, 0))) {
			assertTrue(trapdoor.isTrapdoor());
			assertEquals(Cell.Kind.FLOOR, trapdoor.kind());
			assertFalse(trapdoor.hasRoom());
		}
		assertFalse(Cell.SOLID.isTrapdoor());
		assertFalse(Cell.stairs(1, 0).isTrapdoor(), "these have a side, too");
		assertFalse(Cell.climbable(0, 1).isTrapdoor(), "nor is an open one that is climbed in");
	}

	@Test
	void aWaterfallIsWaterToo() {
		assertTrue(Cell.WATER.isWater());
		assertTrue(Cell.WATERFALL.isWater());
		assertFalse(Cell.AVOID.isWater());
		assertFalse(Cell.WATERFALL.hasRoom(), "nobody walks through it");
	}

	@Test
	void blocksHigherThanOneAreAvoided() {
		assertEquals(Cell.AVOID, Cell.of("shulker_box", false, false, 1.5), "open");
	}

	@Test
	void hazardsAreAvoidedWhateverTheirShape() {
		assertEquals(Cell.AVOID, Cell.of("end_gateway", false, true, 0));
		assertEquals(Cell.AVOID, Cell.of("brittle_ice", false, false, 1));
	}

	@Test
	void whatAPlayerWalksOutOfIsToldApartFromWhatIsAlwaysAvoided() {
		assertEquals(Cell.PORTAL, Cell.of("nether_portal", false, true, 0));
		assertEquals(Cell.COBWEB, Cell.of("cobweb", false, true, 0));
	}

	@Test
	void aNetherPortalIsRoomOnTheWayIntoOne() {
		assertEquals(Cell.OPEN, Cell.intoPortal("nether_portal", "nether_portal"));
	}

	@Test
	void anEndPortalIsAFloorBetweenItsFramesOnTheWayIntoOne() {
		assertEquals(Cell.Kind.FLOOR, Cell.intoPortal("end_portal", "end_portal").kind());
		assertEquals(Cell.SOLID, Cell.intoPortal("end_portal", "end_portal_frame"));
	}

	@Test
	void everythingElseIsTheSameOnTheWayIntoAPortal() {
		assertNull(Cell.intoPortal("nether_portal", "end_portal"), "the other kind");
		assertNull(Cell.intoPortal("end_portal", "nether_portal"), "the other kind");
		assertNull(Cell.intoPortal("nether_portal", "lava"));
		assertNull(Cell.intoPortal("end_portal", "lava"));
	}

	@Test
	void whoeverIsInLavaSwimsInIt() {
		assertEquals(Cell.WATER, Cell.inLava("lava"));
		assertNull(Cell.inLava("water"), "the same as ever");
		assertNull(Cell.inLava("fire"), "the same as ever");
	}

	@Test
	void whatHurtsIsHarmfulWhateverItsShape() {
		assertEquals(Cell.HARMFUL, Cell.of("lava", true, true, 0));
		assertEquals(Cell.HARMFUL, Cell.of("fire", false, true, 0));
		assertEquals(Cell.HARMFUL, Cell.of("magma_block", false, false, 1));
	}

	@Test
	void aMagmaBlockIsAHotFloorForWhoSneaks() {
		assertEquals(Cell.HOT, Cell.sneaking("magma_block"));
		assertTrue(Cell.HOT.isHot());
		assertEquals(1, Cell.HOT.top());
		assertFalse(Cell.HOT.hasRoom());
		assertFalse(Cell.HOT.isFloor(), "so that whoever digs a tunnel keeps a floor that does not burn");
		assertFalse(Cell.SOLID.isHot());
		for (String other : List.of("lava", "fire", "campfire", "cactus", "stone")) assertNull(Cell.sneaking(other), other);
	}

	@Test
	void whoPutsOutFiresIsToldOfThemAndStillAvoidsThem() {
		for (String fire : new String[] {"fire", "soul_fire"}) assertEquals(Cell.FIRE, Cell.puttingOut(fire), fire);
		assertNull(Cell.puttingOut("campfire"), "a hit takes it away");
		assertEquals(Cell.HOT, Cell.puttingOut("magma_block"), "they sneak there as well");
		assertTrue(Cell.FIRE.isHarmful());
		assertFalse(Cell.FIRE.hasRoom());
		assertFalse(Cell.TO_PUT_OUT.isHarmful());
		assertTrue(Cell.TO_PUT_OUT.hasRoom());
		assertTrue(Cell.TO_PUT_OUT.isWide());
	}

	@Test
	void whatIsClimbedIsRoomAndScaffoldingAFloorAsWell() {
		for (Cell cell : new Cell[] {Cell.climbable(0, 0), Cell.climbable(1, 0), Cell.SCAFFOLDING}) {
			assertTrue(cell.isClimbable() && cell.hasRoom(), cell.toString());
			assertFalse(cell.isFloor(), cell.toString());
		}
		assertTrue(Cell.climbable(0, 0).isWide(), "vines");
		assertFalse(Cell.climbable(1, 0).isWide(), "a ladder");
		assertTrue(Cell.SCAFFOLDING.top() == 1 && Cell.SCAFFOLDING.givesWay());
		assertTrue(Cell.PLATFORM.top() == 1 && Cell.PLATFORM.givesWay());
		assertFalse(Cell.PLATFORM.hasRoom() || Cell.PLATFORM.isClimbable(), "with nothing under it");
		assertFalse(Cell.SOLID.givesWay());
	}
}
