package wayfarer.core.building;

import org.junit.jupiter.api.Test;
import wayfarer.core.building.Directions.Block;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class DirectionsTest {
	private static final List<String> AROUND = List.of("north", "south", "west", "east");

	@Test
	void withoutSuchBlocksNothingIsRefused() {
		assertNull(Directions.refusal(List.of()));
	}

	@Test
	void eachBlockIsNamedWithWhatItsDirectionMeans() {
		assertEquals("ERR INVALID_ARGUMENT | the design does not say which way these are to stand: hopper[facing=], oak_sign[rotation=]"
				+ " | hint=write that in brackets behind each id, such as hopper[facing=east]."
				+ " facing= of hopper is the side to which it hands things on: down, north, south, west, east; a line of inspect_area without it means down."
				+ " rotation= of oak_sign is the side from which one reads or sees it, 0 for south, 4 for west, 8 for north, 12 for east and the numbers in between for what is"
				+ " in between; a line of inspect_area without it means 0",
			Directions.refusal(List.of(new Block("hopper", "facing", List.of("down", "north", "south", "west", "east"), "down"),
				new Block("oak_sign", "rotation", List.of("0", "1"), "0"))).text());
	}

	@Test
	void blocksForWhichTheSameIsToBeSaidAreToldTogether() {
		String reply = Directions.refusal(List.of(facing("oak_stairs"), facing("chest"), facing("stone_brick_stairs"), facing("furnace"))).text();
		assertEquals("write that in brackets behind each id, such as oak_stairs[facing=east]. facing= of oak_stairs, stone_brick_stairs is the way up: north, south, west, east;"
			+ " a line of inspect_area without it means north. facing= of chest, furnace is the side on which its front or its tip is: north, south, west, east; a line of"
			+ " inspect_area without it means north", reply.substring(reply.indexOf("hint=") + 5));
	}

	@Test
	void whatFacingMeansGoesByTheKindOfBlock() {
		assertMeans("the side away from its hinge", facing("oak_trapdoor"));
		assertMeans("the way one looks who walks in from outside", facing("oak_door"));
		assertMeans("the way from its foot to its head", facing("red_bed"));
		assertMeans("a way through it", facing("oak_fence_gate"));
		assertMeans("the side from which the signal comes", facing("repeater"));
		assertMeans("the side from which the signal comes", facing("comparator"));
		assertMeans("the side on which its front or its tip is", facing("end_rod"));
		assertMeans("first the side on which its front is, then the one on which its top is", new Block("crafter", "orientation", List.of("north_up"), "north_up"));
	}

	private static void assertMeans(String meaning, Block block) {
		String reply = Directions.refusal(List.of(block)).text();
		assertEquals(meaning, reply.substring(reply.indexOf(" is ", reply.indexOf("= of ")) + 4, reply.lastIndexOf(": ")));
	}

	private static Block facing(String id) {
		return new Block(id, "facing", AROUND, "north");
	}
}
