package wayfarer.core.penning;

import wayfarer.core.observe.Coords;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.stream.Collectors;

/** Why the player does not bring an animal into a pen, whichever animal it is. */
public final class PenRules {
	/** Derived: so deep, there is a place straight behind the gate from which {@link Enclosure#waitingPlace} draws the animal in. */
	public static final int DEEP = 4;
	/**
	 * Measured: how many blocks before the gate have to be free. With a wall that left 1 or 2, 84 of 109 animals came in, with one that left 3, 68 of 71, and with
	 * none all of 480, in pens of random sizes with the gate anywhere in a side.
	 */
	public static final int OPEN_GROUND = 4;
	/** Vanilla: the fence on both sides joins an open gate ({@code FenceBlock.connectsTo}), so that it is as wide as its block. */
	private static final double GATE_WIDTH = 1;

	private PenRules() {
	}

	/**
	 * Null for a kind that fits through a fence gate.
	 *
	 * @param width of a grown one, in blocks
	 */
	public static ToolResult tooWide(String kind, double width) {
		if (width <= GATE_WIDTH) return null;
		return ToolResult.error(ErrorCode.NOT_ALLOWED, "a " + kind + " is " + Math.round(width * 10) / 10.0 + " blocks wide and does not fit through a fence gate, which is 1 wide",
			"name another kind, such as cow, sheep, pig or chicken; tell the user that this tool cannot bring a " + kind + " into a pen");
	}

	/** Through all but one of them, animals would get out meanwhile. */
	public static ToolResult severalOpen(List<Gate> open) {
		return ToolResult.error(ErrorCode.NOT_ALLOWED, "the gates of the pen at " + open.stream().map(PenRules::text).collect(Collectors.joining(" and ")) + " are open",
			"close all but one with switch_block, then call it again");
	}

	/** When the player gets to no place in the pen from which an animal on the lead comes in and gets clear of the gate. */
	public static ToolResult tooSmall(Gate gate) {
		return ToolResult.error(ErrorCode.NOT_ALLOWED, "the pen is too small: an animal on a lead stays up to 4 blocks behind you, so that it would stop in the gate at "
			+ text(gate), "make the pen at least " + DEEP + " blocks deep behind that gate, then call it again");
	}

	/** When the lead draws the animal to another side of the pen, wherever the player leads it from. */
	public static ToolResult notComing(Gate gate) {
		return ToolResult.error(ErrorCode.NOT_PENNED, "it does not come to the gate: something near that keeps it away, such as a wall or a corner of the fence", "make open ground in front of the gate at "
			+ text(gate) + ", " + OPEN_GROUND + " blocks deep and to both sides of it, or place a fence gate on another side of the pen that has open ground in front of it, then"
			+ " call it again");
	}

	/** When somebody has not left the open gate, nor what is in front of it. The error says where the gate is after that. */
	public static ToolResult taken() {
		return ToolResult.error(ErrorCode.NOT_PENNED, "somebody stands in the gate or in front of it, and this tool closes it on nobody, because they could come out on the "
			+ "wrong side", "call it again, which tries once more; when that fails too, call switch_block with the gate and state=closed, which closes it with them in it, then "
			+ "call it again");
	}

	/** @param lies where a lead lies near the player, such as {@code 1,2,3}, or null */
	public static ToolResult withoutLead(String lies) {
		return ToolResult.error(ErrorCode.NO_ITEM, "you carry no lead" + (lies == null ? "" : ", but one lies at " + lies),
			lies == null ? "call craft with item=lead, then call it again" : "call goto to there, which picks it up, then call it again");
	}

	private static String text(Gate gate) {
		return Coords.block(gate.pos().x(), gate.pos().y(), gate.pos().z());
	}
}
