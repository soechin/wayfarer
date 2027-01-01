package wayfarer.core.farming;

import wayfarer.core.building.BlockLines;
import wayfarer.core.building.Rest;
import wayfarer.core.building.Stop;
import wayfarer.core.farming.FieldRules.Work;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.stream.Stream;

/**
 * What the AI is told of a field when a call of {@code farm} is over.
 *
 * @param done  what the call has done
 * @param field how the field is now
 * @param left  what is still to be done in it, as {@link Field#left} tells it
 */
public record FarmReport(Tally done, Field field, List<BlockLines.Block> left) {
	/**
	 * What else there is to say.
	 *
	 * @param pos   where the player is
	 * @param dry   how many blocks of farmland have no water near
	 * @param got   a line for each kind of item of which the player has more than before
	 * @param lying a line for each kind of item that still lies there
	 */
	public record Scene(String pos, int dry, List<String> got, List<String> lying) {
	}

	/** @param stop why nothing more was begun, or null if there was nothing more to do */
	public ToolResult told(Stop stop, Scene scene) {
		Rest rest = new Rest(left, stop, ErrorCode.NOT_FARMED, stop != null && stop.isBreak() ? stop.next(FieldRules.again()) : null, FieldRules::hint);
		if (done.isNothing() && scene.got().isEmpty() && !left.isEmpty()) return rest.nothing("nothing was harvested, tilled or planted", scene.pos(), List.of());
		List<BlockLines.Block> taken = field.taken();
		String next = left.isEmpty() && !taken.isEmpty() ? FieldRules.takeAway() : rest.next();
		Kv first = Kv.of("OK " + done.text()).put("growing", some(field.count(Work.GROWS))).put("ripe", some(field.count(Work.RIPE))).put("empty", some(field.count(Work.EMPTY)))
			.put("not_empty", some(taken.size())).put("dry", some(scene.dry())).put("left", rest.count()).put("stopped", rest.stopped()).put("pos", scene.pos()).quote("hint", next);
		return ToolResult.ok(first + BlockLines.section("crops", crops()) + BlockLines.section("got", scene.got()) + BlockLines.section("left", BlockLines.of(left))
			+ BlockLines.section("not_empty", BlockLines.of(taken)) + BlockLines.section("drops", scene.lying()));
	}

	/** One line for each crop of which there is something to tell. */
	private List<String> crops() {
		return Stream.of(Crop.values()).map(crop -> Kv.of(crop.block()).put("harvested", some(done.harvestedOf(crop))).put("planted", some(done.plantedOf(crop)))
			.put("growing", some(field.count(Work.GROWS, crop))).put("ripe", some(field.count(Work.RIPE, crop))).toString())
			.filter(line -> line.contains(" ")).toList();
	}

	private static Integer some(int count) {
		return count == 0 ? null : count;
	}

	/** The error with what was done before it. */
	public ToolResult addTo(ToolResult error) {
		return error.adding("; so far " + done.text() + " left=" + left.size());
	}
}
