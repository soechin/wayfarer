package wayfarer.core.using;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class BucketRulesTest {
	@Test
	void whatFlowsFillsNoBucket() {
		assertEquals("ERR NOT_ALLOWED | water at 1,2,3 flows, and a bucket takes only a source"
			+ " | hint=go along it with goto to where it comes from, then use the bucket on the source there",
			BucketRules.noSource("bucket", "water at 1,2,3", true, List.of()).text());
	}

	@Test
	void anythingElseFillsNoBucketEither() {
		assertEquals("ERR NOT_ALLOWED | air at 1,2,3 is no source of water or lava | hint=call get_surroundings: it tells where water and lava are",
			BucketRules.noSource("bucket", "air at 1,2,3", false, List.of()).text());
	}

	@Test
	void aBottleTakesOnlyWater() {
		assertEquals("ERR NOT_ALLOWED | lava at 1,2,3 is no source of water | hint=call get_surroundings: it tells where water is",
			BucketRules.noSource("glass_bottle", "lava at 1,2,3", false, List.of()).text());
		assertEquals("ERR NOT_ALLOWED | water at 1,2,3 flows, and a glass_bottle takes only a source"
			+ " | hint=use the glass_bottle on a source that you see: water at 1,2,5",
			BucketRules.noSource("glass_bottle", "water at 1,2,3", true, List.of("water at 1,2,5")).text());
	}

	@Test
	void namesTheSourcesThatThePlayerSees() {
		assertEquals("ERR NOT_ALLOWED | lava at 1,2,3 flows, and a bucket takes only a source"
			+ " | hint=use the bucket on a source that you see: lava at 1,2,5, lava at 1,2,6",
			BucketRules.noSource("bucket", "lava at 1,2,3", true, List.of("lava at 1,2,5", "lava at 1,2,6")).text());
	}

	@Test
	void waterIsNotPouredWhereItEvaporates() {
		assertEquals("ERR NOT_ALLOWED | water evaporates at once in this dimension | hint=use it in the overworld",
			BucketRules.evaporates("water", true).text());
		assertNull(BucketRules.evaporates("water", false));
	}

	@Test
	void lavaDoesNotEvaporate() {
		assertNull(BucketRules.evaporates("lava", true));
	}

	@Test
	void waterMayBePoured() {
		assertNull(BucketRules.pour("water", null, false));
	}

	@Test
	void nothingIsPouredIntoASourceOfTheSame() {
		assertEquals("ERR NOT_ALLOWED | water is already there | hint=pick another place", BucketRules.pour("water", "water", false).text());
	}

	@Test
	void waterIsNotPouredIntoASourceOfLava() {
		assertEquals("ERR NOT_ALLOWED | the water would take the place of the lava there and make no obsidian of it"
			+ " | hint=pour it beside or above the lava, which turns the lava into obsidian", BucketRules.pour("water", "lava", false).text());
	}

	@Test
	void lavaIsPouredWhereItHardens() {
		assertNull(BucketRules.pour("lava", null, true));
		assertNull(BucketRules.pour("lava", "water", true));
	}

	@Test
	void lavaIsNotPouredWhereItWouldFlow() {
		assertEquals("ERR NOT_ALLOWED | the lava would not turn into obsidian there, but flow on and burn things"
			+ " | hint=pour it where water is right above the place or on one of its four sides", BucketRules.pour("lava", null, false).text());
	}
}
