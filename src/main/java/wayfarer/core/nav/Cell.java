package wayfarer.core.nav;

import java.util.Set;

/**
 * What one block space means for walking.
 *
 * @param kind  what the player can do with it
 * @param top   how high above the bottom of the block a player stands in the middle of it: 1 on a full block, less on a
 *              partial one, and 0 where there is nothing to stand on
 * @param sideX the x offset of the neighbor on the side that matters: for stairs the one they go down to, for a doorway the
 *              one that the leaf of the door is toward, for a ladder the one that it hangs on, for a closed trapdoor the one
 *              that its hinge is on, for a closed fence gate the one that it faces; otherwise 0
 * @param sideZ the z offset of that neighbor
 */
public record Cell(Kind kind, double top, int sideX, int sideZ) {
	public enum Kind {
		/** Something to stand on, never to walk through. */
		FLOOR,
		/** A floor made of two halves: the player walks up over the lower one without a jump. */
		STAIRS,
		/** A floor that a fall turns into dirt, which destroys the crop. */
		FARMLAND,
		/** Nothing to collide with and nothing harmful: room for the player's body. */
		OPEN,
		/** Room for the body as well, but for the leaf of a door on one side, open or not: {@link #doorway}. */
		DOORWAY,
		/**
		 * Room for the body as well, but for what is as thick as the leaf of a door on one side, if there is anything: {@link #climbable}. The player gets up and
		 * down in it, see {@link Climb}. On top of {@link #SCAFFOLDING} they stand, too. Only whoever climbs is told of it: for everybody else a ladder
		 * and scaffolding are avoided, and vines are nothing.
		 */
		CLIMBABLE,
		/** A floor for whoever is above it, and never to walk through. From below nobody gets onto it with a jump, because it holds up nobody who comes from there: {@link #PLATFORM}. */
		PLATFORM,
		/**
		 * A full block to stand on that burns whoever does not sneak there: a magma block. Only whoever sneaks over it is told of it, see {@link HotFloor}: for
		 * everybody else it is one of the {@link #HARMFUL_BLOCKS}.
		 */
		HOT,
		/** Neither stood on nor walked through: blocks without a flat top, lower ones than a full block with water in them, and {@link #HAZARDS}. */
		AVOID,
		/** Avoided like that, except by a player who is in it already and swims out of it: {@link Swim}. Lava is as well for one who is {@link #inLava}. */
		WATER,
		/** Water that falls: the same, but whoever is in it gets down as well as up. */
		WATERFALL,
		/** Water that carries whoever is in it up or down: avoided like that, except by a player whom it holds already, see {@link Bubbles}. */
		BUBBLES,
		/** Avoided like that, unless the player is in that portal already: a nether portal. {@link Grid#leaving} */
		PORTAL,
		/** Avoided like a portal, and routes keep away from it as well: {@link #HARMFUL_BLOCKS}. */
		HARMFUL,
		/** The same, but a hit puts it out: {@link #FIRES}. Only whoever does that on the way is told of it: for everybody else it is {@link #HARMFUL}. */
		FIRE,
		/** Such a fire for a route on which the player puts it out before they get there: room for the body. Only {@code Doors} and {@link Grid#puttingOut} tell of it. */
		TO_PUT_OUT,
		/** Avoided like a portal: a cobweb, in which the player gets on at a quarter of the speed (vanilla {@code WebBlock.entityInside}), and cannot jump. */
		COBWEB,
		/** Not loaded on the client, so unknown. */
		UNLOADED
	}

	/** A full block. */
	public static final Cell SOLID = floor(1);
	public static final Cell OPEN = new Cell(Kind.OPEN, 0, 0, 0);
	/** Vanilla: whoever is above it stands on it, and everybody else gets through it ({@code ScaffoldingBlock.getCollisionShape}). */
	public static final Cell SCAFFOLDING = new Cell(Kind.CLIMBABLE, 1, 0, 0);
	/**
	 * Scaffolding with nothing under it. Vanilla: it has a bottom, which is 2/16 thick ({@code ScaffoldingBlock.SHAPE_UNSTABLE_BOTTOM}). Design choice: nobody goes
	 * into it. Cost: there is no way up from below, where it is reached only through its bottom.
	 */
	public static final Cell PLATFORM = new Cell(Kind.PLATFORM, 1, 0, 0);
	public static final Cell HOT = new Cell(Kind.HOT, 1, 0, 0);
	public static final Cell AVOID = new Cell(Kind.AVOID, 0, 0, 0);
	public static final Cell WATER = new Cell(Kind.WATER, 0, 0, 0);
	public static final Cell WATERFALL = new Cell(Kind.WATERFALL, 0, 0, 0);
	public static final Cell BUBBLES = new Cell(Kind.BUBBLES, 0, 0, 0);
	public static final Cell PORTAL = new Cell(Kind.PORTAL, 0, 0, 0);
	public static final Cell HARMFUL = new Cell(Kind.HARMFUL, 0, 0, 0);
	public static final Cell FIRE = new Cell(Kind.FIRE, 0, 0, 0);
	public static final Cell TO_PUT_OUT = new Cell(Kind.TO_PUT_OUT, 0, 0, 0);
	public static final Cell COBWEB = new Cell(Kind.COBWEB, 0, 0, 0);
	public static final Cell UNLOADED = new Cell(Kind.UNLOADED, 0, 0, 0);

	/** Vanilla: its id without {@code minecraft:}, whether it flows or not. */
	private static final String LAVA = "lava";
	private static final String MAGMA = "magma_block";

	/** Vanilla: the lower half of stairs is as high as a slab, half a block ({@code StairBlock.SHAPE_STRAIGHT}). */
	static final double STAIR = 0.5;

	/**
	 * Vanilla: how thick the leaf of a door is ({@code DoorBlock.SHAPES}, 13 to 16 sixteenths of the block). It is as high and as wide as the block. So are a
	 * ladder ({@code LadderBlock.SHAPES}) and an open trapdoor ({@code TrapDoorBlock.SHAPES}).
	 */
	public static final double LEAF = 3.0 / 16;

	/**
	 * Block ids (without {@code minecraft:}) that hurt whoever gets into or onto them, whatever their shape. Vanilla:
	 * lava, fire, soul fire, campfires and magma blocks burn, cactuses and sweet berry bushes prick, wither roses wither,
	 * and in powder snow the player sinks and freezes.
	 */
	private static final Set<String> HARMFUL_BLOCKS = Set.of(LAVA, "fire", "soul_fire", "campfire", "soul_campfire", MAGMA,
		"cactus", "sweet_berry_bush", "wither_rose", "powder_snow");

	/** Vanilla: those of them that one hit puts out, whatever is in the hand ({@code Blocks.FIRE} and {@code Blocks.SOUL_FIRE}: {@code instabreak}). */
	private static final Set<String> FIRES = Set.of("fire", "soul_fire");

	/**
	 * Block ids avoided whatever their shape, although they do not hurt. Vanilla: end portals and gateways move the player to
	 * another place, a big dripleaf tips over, brittle ice cracks with every step and breaks at the fourth
	 * ({@code CrackingIceBlock.MAX_AGE}), and sculk sensors and shriekers are set off by whoever steps on them, which can call a warden.
	 */
	private static final Set<String> HAZARDS = Set.of("end_portal", "end_gateway", "big_dripleaf", "brittle_ice",
		"sculk_sensor", "calibrated_sculk_sensor", "sculk_shrieker");

	/** Vanilla: the water above a magma block or soul sand. */
	private static final String BUBBLE_COLUMN = "bubble_column";

	/** Vanilla: whoever stands in it is taken to another dimension, but only after 4 seconds, and comes out in one there. */
	private static final String NETHER_PORTAL = "nether_portal";

	/** Vanilla: how high an end portal reaches in its block ({@code EndPortalBlock.SHAPE}). */
	private static final double END_PORTAL_TOP = 0.75;

	/** A floor {@code top} above the bottom of its block. */
	static Cell floor(double top) {
		return new Cell(Kind.FLOOR, top, 0, 0);
	}

	/**
	 * Stairs that go down to the neighbor at this offset; without an offset, an inner corner, which has a high half on
	 * every side. In the middle of the block the body rests on the upper half, so they are as high as a full block.
	 */
	public static Cell stairs(int lowX, int lowZ) {
		return new Cell(Kind.STAIRS, 1, lowX, lowZ);
	}

	/**
	 * One half of a door, whose leaf is on the side toward the neighbor at this offset, whether that is because it is open or because it is closed;
	 * without an offset, one whose leaf is on no side.
	 */
	public static Cell doorway(int leafX, int leafZ) {
		return new Cell(Kind.DOORWAY, 0, leafX, leafZ);
	}

	/** A closed trapdoor, which is a floor like any other for whoever walks over it, with its hinge on the side toward the neighbor at this offset. */
	public static Cell trapdoor(double top, int hingeX, int hingeZ) {
		return new Cell(Kind.FLOOR, top, hingeX, hingeZ);
	}

	/** What the player climbs in, with what hangs on the side toward the neighbor at this offset, such as a ladder; without an offset, there is nothing to run into, as in vines. */
	public static Cell climbable(int sideX, int sideZ) {
		return new Cell(Kind.CLIMBABLE, 0, sideX, sideZ);
	}

	/** A closed fence gate, which is avoided like the fence around it, and faces the neighbor at this offset. */
	public static Cell gate(int faceX, int faceZ) {
		return new Cell(Kind.AVOID, 0, faceX, faceZ);
	}

	/** Whether it is a closed {@link #gate}. */
	public boolean isGate() {
		return kind == Kind.AVOID && (sideX != 0 || sideZ != 0);
	}

	/** Whether it is a closed {@link #trapdoor}. */
	public boolean isTrapdoor() {
		return kind == Kind.FLOOR && (sideX != 0 || sideZ != 0);
	}

	/** Whether a body can be in it, although not everywhere in a doorway or on a ladder: see {@link Gap}. */
	boolean hasRoom() {
		return kind == Kind.OPEN || kind == Kind.DOORWAY || kind == Kind.CLIMBABLE || kind == Kind.TO_PUT_OUT;
	}

	/** Whether a body in it has nothing to run into on any side. */
	boolean isWide() {
		return kind == Kind.OPEN || kind == Kind.TO_PUT_OUT || kind == Kind.CLIMBABLE && sideX == 0 && sideZ == 0;
	}

	/** Whether it hurts whoever gets into it, as it is now. */
	boolean isHarmful() {
		return kind == Kind.HARMFUL || kind == Kind.FIRE;
	}

	/** Whether it burns whoever stands on it and does not sneak. */
	boolean isHot() {
		return kind == Kind.HOT;
	}

	boolean isClimbable() {
		return kind == Kind.CLIMBABLE;
	}

	/** Whether that floor holds up only whoever is above it already, so that somebody beside it who jumps goes into it or against its bottom instead of onto it. */
	boolean givesWay() {
		return kind == Kind.CLIMBABLE || kind == Kind.PLATFORM;
	}

	/** Whether somebody can stand on it who gets from there onto a full block beside it without a jump. */
	public boolean isFloor() {
		return (kind == Kind.FLOOR || kind == Kind.STAIRS || kind == Kind.FARMLAND) && 1 - top <= Body.STEP_HEIGHT;
	}

	/** Whether it is a floor as high as its block, such as a full block or a closed trapdoor in its upper half. */
	public boolean isFull() {
		return kind == Kind.FLOOR && top == 1;
	}

	/** Whether it closes a way no less than a full block: nobody gets through it, nor onto it any lower. */
	public boolean closesAsFull() {
		return isFull() || kind == Kind.AVOID;
	}

	/** Whether a player who is in it swims. */
	public boolean isWater() {
		return kind == Kind.WATER || kind == Kind.WATERFALL;
	}

	/** Whether the leaf of a door or a ladder is on the side toward the neighbor at this offset, so that nobody can cross that side. */
	public boolean bars(int x, int z) {
		return !Gap.of(this).isOpenTo(x, z);
	}

	/**
	 * The one place that decides what a loaded block is; only {@link #stairs}, a {@link #doorway}, a {@link #trapdoor}, a {@link #gate}, a {@link #WATERFALL}
	 * and what is {@link Kind#CLIMBABLE} are told apart by the caller.
	 *
	 * @param id          block id without {@code minecraft:}
	 * @param fluid       whether the block holds water or lava, including waterlogged blocks
	 * @param noCollision whether its collision shape is empty
	 * @param flatTop     the height of its collision shape if the top is flat and covers the whole block, otherwise 0. On one as high as the
	 *                    block, water in it does not get to the feet
	 */
	public static Cell of(String id, boolean fluid, boolean noCollision, double flatTop) {
		if (HARMFUL_BLOCKS.contains(id)) return HARMFUL;
		if (id.equals(NETHER_PORTAL)) return PORTAL;
		if (id.equals(BUBBLE_COLUMN)) return BUBBLES;
		if (id.equals("cobweb")) return COBWEB;
		if (HAZARDS.contains(id)) return AVOID;
		if (noCollision) return fluid ? WATER : OPEN;
		if (flatTop == 0 || flatTop > 1 || fluid && flatTop < 1) return AVOID;
		if (id.equals("farmland")) return new Cell(Kind.FARMLAND, flatTop, 0, 0);
		return flatTop == 1 ? SOLID : floor(flatTop);
	}

	/** What a block is instead for a player who is in lava, or null if it is the same for them: they swim in lava as in water, only slower. */
	public static Cell inLava(String id) {
		return id.equals(LAVA) ? WATER : null;
	}

	/**
	 * What a block is instead for a player who sneaks where the floor burns, or null if it is the same for them. Vanilla: a magma block hurts nobody who does
	 * ({@code MagmaBlock.stepOn}).
	 */
	public static Cell sneaking(String id) {
		return id.equals(MAGMA) ? HOT : null;
	}

	/** The same for one who also puts out the fires that are in the way. */
	public static Cell puttingOut(String id) {
		return FIRES.contains(id) ? FIRE : sneaking(id);
	}

	/**
	 * What a block is instead for a player who is to get into a portal, or null if it is the same for them. A nether portal is room for the
	 * body. An end portal is a floor to come down on, and the player is gone when they touch it. The frame around it holds them up in the
	 * middle as a full block does, on the eye in it: an open portal has one in each frame. The other kind of portal stays avoided.
	 *
	 * @param portal the id of the portal to get into
	 * @param id     the id of the block
	 */
	public static Cell intoPortal(String portal, String id) {
		if (portal.equals(NETHER_PORTAL)) return id.equals(NETHER_PORTAL) ? OPEN : null;
		return switch (id) {
			case "end_portal" -> floor(END_PORTAL_TOP);
			case "end_portal_frame" -> SOLID;
			default -> null;
		};
	}
}
