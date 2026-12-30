package wayfarer.core.penning;

import wayfarer.core.nav.Body;
import wayfarer.core.nav.Pos;

/**
 * A fence gate of a pen, for whoever goes through it along its middle line.
 *
 * @param pos where it is
 * @param in  the offset from there to the place behind it in the pen, one block to a side
 */
public record Gate(Pos pos, Pos in) {
	/** Vanilla: half of how thick the planks of a closed one are, which is 4 sixteenths of a block in its middle ({@code FenceGateBlock.SHAPE_COLLISION}). */
	private static final double PLANKS = 2.0 / 16;
	/** Vanilla: and how high they keep somebody out ({@code FenceGateBlock.SHAPE_COLLISION}). */
	static final double HEIGHT = 1.5;
	/** Derived: how far the middle of the player is from the middle of the gate when they touch its planks. */
	private static final double TOUCHING = PLANKS + Body.HALF_WIDTH;
	/**
	 * Derived: from how far the player stops who comes to the open gate at a walk, so that they stand before the planks and not between them: 0.216 blocks for the
	 * last tick, and 0.26 that they slide on (0.546 of the speed is left after a tick on the ground).
	 */
	private static final double STOPS = TOUCHING + 0.48;
	/** Design choice: the player counts as touching a gate that is so near, as in blockagent ({@code PenDoor.SNUG_GAP}). Cost: a gap that nothing fits through. */
	private static final double SNUG = 0.05;
	/**
	 * Derived: a gate is 1 block wide and the player 0.6, so in its middle there are 0.2 on each side, and so far beside it 0.35 on one. The narrowest young
	 * animal that is kept in a pen is a lamb or a calf, 0.45 wide (vanilla {@code EntityTypes}: 0.9, half of it for the young). As in blockagent
	 * ({@code PenDoor.SNUG_OFF_CENTER}). Cost: a chicken or its young, at most 0.4 wide, still fits through.
	 */
	private static final double OFF_MIDDLE = 0.15;
	/** Design choice: how far past the point that they walk to the player looks, so that they come to the middle line rather than cross it. Cost: none seen. */
	private static final double AHEAD = 1;
	/**
	 * Derived: by how many ticks somebody is ahead of where the player sees them until the gate is closed on the server: one to look at it, one for the click, one
	 * for the server to hear of it when it is near, and up to 3 for which the client does not hear where a mob is (vanilla {@code EntityType.updateInterval}).
	 * Cost: on a server far away somebody can still walk into it as it closes.
	 */
	public static final int CLOSES_IN = 6;
	/** Design choice: a body that is so little in the planks only touches them: an animal often stands right at the fence. Cost: none, nobody sees it. */
	private static final double TOUCHES = 0.001;
	/** Derived: the block right before the gate and the one right behind it end so far from its middle. */
	private static final double DOORWAY = 1.5;

	/** The place behind it in the pen. */
	public Pos inside() {
		return pos.offset(in.x(), 0, in.z());
	}

	/** The place in front of it outside of the pen. */
	public Pos outside() {
		return pos.offset(-in.x(), 0, -in.z());
	}

	/** How far that is past the middle of the gate, into the pen; negative outside of it. */
	public double depth(double x, double z) {
		return (x - pos.x() - 0.5) * in.x() + (z - pos.z() - 0.5) * in.z();
	}

	/** How far that is beside its middle line, to one side; negative on the other. */
	private double aside(double x, double z) {
		return (x - pos.x() - 0.5) * in.z() + (z - pos.z() - 0.5) * in.x();
	}

	/** Whether the player stands in the block before it on one side or the other, so that they get straight to it. */
	public boolean isBefore(Footprint player, boolean inside) {
		double depth = depth(player.x(), player.z()) * (inside ? 1 : -1);
		return depth > 0 && depth <= 1 + OFF_MIDDLE + SNUG && Math.abs(aside(player.x(), player.z())) <= 0.5 - Body.HALF_WIDTH && isLevel(player);
	}

	/** Whether nobody fits between the player and the closed gate, nor past them on a side once it opens. */
	public boolean isSnug(Footprint player) {
		return Math.abs(depth(player.x(), player.z())) <= TOUCHING + SNUG && Math.abs(aside(player.x(), player.z())) <= OFF_MIDDLE && isLevel(player);
	}

	/** Whether the player who walks up to the open gate stops now, so that they stand right before it and fill it. */
	public boolean fills(Footprint player) {
		return Math.abs(depth(player.x(), player.z())) <= STOPS && Math.abs(aside(player.x(), player.z())) <= 0.5 - Body.HALF_WIDTH && isLevel(player);
	}

	/**
	 * Whether the gate would close on somebody.
	 *
	 * @param before where they were {@link #CLOSES_IN} ticks ago: until it is closed they come toward it as far again
	 */
	public boolean catches(Footprint body, Footprint before) {
		double far = Math.abs(depth(body.x(), body.z()));
		double comes = Math.max(0, Math.abs(depth(before.x(), before.z())) - far);
		return far < PLANKS + body.half() - TOUCHES + comes && Math.abs(aside(body.x(), body.z())) < 0.5 + body.half() && isLevel(body);
	}

	/**
	 * Whether a mob that the gate closes on gets back into the pen by itself. Vanilla: when the middle of its body is in the block of the gate, it looks for a way
	 * from one that a corner of its body is in ({@code WalkNodeEvaluator.getStart}), and for so much of it in the pen, that is the one behind the gate.
	 *
	 * @param before as for {@link #catches}
	 */
	public boolean letsIn(Footprint body, Footprint before) {
		double depth = depth(body.x(), body.z());
		double comesOut = Math.max(0, depth(before.x(), before.z()) - depth);
		return depth - comesOut + body.half() > 0.5 && Math.abs(aside(body.x(), body.z())) <= 0.5 && isLevel(body);
	}

	/** Whether somebody in the pen stands right behind the gate, in the way of an animal that comes in: the middle of their body is in the block there. */
	public boolean isBehind(Footprint body) {
		double depth = depth(body.x(), body.z());
		return depth > 0 && depth <= DOORWAY && Math.abs(aside(body.x(), body.z())) <= 0.5 && isLevel(body);
	}

	/** Whether an animal is right before the gate or in it, so that it comes in as soon as that opens. */
	public boolean isAt(Footprint animal) {
		double depth = depth(animal.x(), animal.z());
		return Math.abs(depth) <= DOORWAY && Math.abs(aside(animal.x(), animal.z())) <= 0.5 && isLevel(animal);
	}

	private boolean isLevel(Footprint body) {
		return Math.abs(body.y() - pos.y()) < HEIGHT;
	}

	/** The way to look for the player to walk along the middle line to so far past the middle of the gate, see {@link #depth}. */
	public float yaw(double x, double z, double depth) {
		double far = depth + (depth > depth(x, z) ? AHEAD : -AHEAD);
		double dx = pos.x() + 0.5 + far * in.x() - x;
		double dz = pos.z() + 0.5 + far * in.z() - z;
		return (float) Math.toDegrees(Math.atan2(-dx, dz));
	}
}
