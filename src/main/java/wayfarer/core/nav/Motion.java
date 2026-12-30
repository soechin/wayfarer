package wayfarer.core.nav;

/**
 * How the player is moving at the end of a tick, and what the keys can do about it in the next one.
 *
 * @param x        the player's exact x, the middle of the body
 * @param y        the exact height of the feet
 * @param z        the player's exact z
 * @param vx       the x speed carried into the next tick, in blocks per tick
 * @param vy       the upward speed carried into the next tick
 * @param vz       the z speed carried into the next tick
 * @param onGround whether the player stands on something
 * @param blocked  whether the player ran into something sideways last tick
 * @param push     the speed one tick of walking keys adds, see {@link Body#push}
 * @param keep     the part of the horizontal speed kept each tick, see {@link Body#keep}
 */
public record Motion(double x, double y, double z, double vx, double vy, double vz, boolean onGround, boolean blocked, double push,
	double keep) {
	/** Whether the middle of the body is in the block's column, at any height. */
	boolean over(Pos block) {
		return Math.floor(x) == block.x() && Math.floor(z) == block.z();
	}

	/** The block that the feet are in. */
	Pos feet() {
		return new Pos((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
	}

	/** Whether any part of the body is in the block's column, so that the block can hold the player up. */
	boolean touches(Pos block) {
		return reaches(x - block.x()) && reaches(z - block.z());
	}

	private static boolean reaches(double inBlock) {
		return inBlock > -Body.HALF_WIDTH && inBlock < 1 + Body.HALF_WIDTH;
	}

	double speed() {
		return Math.hypot(vx, vz);
	}

	/** Derived: without keys the speed shrinks by {@link #keep} each tick, which adds up to speed / (1 - keep) blocks. */
	private double coast(double speed) {
		return speed / (1 - keep);
	}

	/** Blocks the player still slides if no key is pressed. */
	double coast() {
		return coast(speed());
	}

	/** How far from there the player comes to rest when they let go of the keys now, seen from above. */
	public double restsFrom(double toX, double toZ) {
		return Math.hypot(x + coast(vx) - toX, z + coast(vz) - toZ);
	}

	/** How far it is along x from the middle of the body to the middle of what is free in the block. */
	double toMiddleX(Pos block, Gap gap) {
		return block.x() + gap.middleX() - x;
	}

	/** Like {@link #toMiddleX}, for z. */
	double toMiddleZ(Pos block, Gap gap) {
		return block.z() + gap.middleZ() - z;
	}

	/** How far the middle of the body is from the middle of the block, seen from above. */
	double distance(Pos block) {
		return Math.hypot(toMiddleX(block, Gap.WHOLE), toMiddleZ(block, Gap.WHOLE));
	}

	/** The part of the x speed that does not lead straight to the middle of the block: to a side of the way there, or away from it. */
	double asideX(Pos block) {
		return vx - leading(block) * toMiddleX(block, Gap.WHOLE);
	}

	/** Like {@link #asideX}, for z. */
	double asideZ(Pos block) {
		return vz - leading(block) * toMiddleZ(block, Gap.WHOLE);
	}

	/** Which part of the way to the middle of the block the speed takes the player in a tick; 0 when it leads away. */
	private double leading(Pos block) {
		double toX = toMiddleX(block, Gap.WHOLE);
		double toZ = toMiddleZ(block, Gap.WHOLE);
		double square = toX * toX + toZ * toZ;
		return square == 0 ? 0 : Math.max(0, (vx * toX + vz * toZ) / square);
	}

	/** Blocks the player still slides to a side of the straight way to the middle of the block if no key is pressed. */
	double coastAside(Pos block) {
		return coast(Math.hypot(asideX(block), asideZ(block)));
	}

	/** Whether the whole body is inside the block's sides. */
	public boolean isInside(Pos block) {
		return isInsideAfter(0, block);
	}

	/**
	 * Whether the player, sliding on without keys, comes to rest with the whole body inside the block's sides. The game drops
	 * the last bit of speed, {@link Body#MIN_SPEED}, so the player can stop a little earlier than {@link #coast} says.
	 */
	boolean restsInside(Pos block) {
		return isInsideAfter(1, block) && isInsideAfter(Math.max(0, 1 - Body.MIN_SPEED / speed()), block);
	}

	/** The same as {@link #isInside} after this part of the slide. */
	private boolean isInsideAfter(double part, Pos block) {
		return inside(x + part * coast(vx) - block.x()) && inside(z + part * coast(vz) - block.z());
	}

	private static boolean inside(double inBlock) {
		return inBlock >= Body.HALF_WIDTH && inBlock <= 1 - Body.HALF_WIDTH;
	}

	/** The x where the middle of the body comes to rest without keys. */
	double restX() {
		return x + coast(vx);
	}

	/** Like {@link #restX}, for z. */
	double restZ() {
		return z + coast(vz);
	}

	/**
	 * How far into the block {@code to} the middle of the body comes to rest without keys, measured from the side it
	 * shares with the column of {@code from}, a neighbor.
	 */
	double restDepth(Pos from, Pos to) {
		return depth(restX(), restZ(), from, to);
	}

	/** The same as {@link #restDepth}, but where the middle of the body is now. */
	double depth(Pos from, Pos to) {
		return depth(x, z, from, to);
	}

	private static double depth(double x, double z, Pos from, Pos to) {
		double inX = x - to.x();
		double inZ = z - to.z();
		if (to.x() != from.x()) return to.x() > from.x() ? inX : 1 - inX;
		return to.z() > from.z() ? inZ : 1 - inZ;
	}

	/** Whether part of the body is beside the straight way from the block {@code from} to its neighbor {@code to}, which is as wide as what is free in both. */
	boolean reachesOverSide(Pos from, Pos to, Gap gap) {
		return to.x() != from.x() ? reachesOver(z - from.z(), gap.minZ(), gap.maxZ()) : reachesOver(x - from.x(), gap.minX(), gap.maxX());
	}

	private static boolean reachesOver(double inBlock, double min, double max) {
		return inBlock < min + Body.HALF_WIDTH || inBlock > max - Body.HALF_WIDTH;
	}

	/** The part of the x speed that would carry the body's side past the side of what is free in {@code block}, or 0 if it stays in. */
	double excessX(Pos block, Gap gap) {
		return excess(x - block.x(), vx, gap.minX(), gap.maxX());
	}

	/** Like {@link #excessX}, for z. */
	double excessZ(Pos block, Gap gap) {
		return excess(z - block.z(), vz, gap.minZ(), gap.maxZ());
	}

	private double excess(double inBlock, double speed, double min, double max) {
		double rest = inBlock + coast(speed);
		boolean over = speed > 0 ? rest > max - Body.HALF_WIDTH : rest < min + Body.HALF_WIDTH;
		return over ? speed : 0;
	}
}
