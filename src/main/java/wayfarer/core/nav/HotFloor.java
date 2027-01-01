package wayfarer.core.nav;

/** When a player has to sneak because the floor burns whoever does not, such as a magma block: {@link Cell#HOT}. */
public final class HotFloor {
	private HotFloor() {
	}

	/**
	 * Whether to press sneak in the next tick: when a part of the body is over such a floor, or gets there by then. Vanilla: the block that is nearest to the
	 * middle of the body burns them ({@code Entity.mainSupportingBlockPos}), in each tick in which they stand ({@code Entity.applyEffectsFromBlocks}), so whoever sneaks
	 * from the first part on is never too late. It counts when they can get onto it without a jump, and in the air when they come down on it within two ticks.
	 * Measured: the server learns that they have landed one tick before it learns of a key that they press in the same tick.
	 *
	 * @param grid as somebody knows it who sneaks over such floors
	 */
	public static boolean burns(Grid grid, Motion m) {
		if (!m.onGround() && m.vy() >= 0) return false;
		double highest = m.y() + (m.onGround() ? Body.STEP_HEIGHT : 0);
		double lowest = m.y() - (m.onGround() ? Body.STEP_HEIGHT : -m.vy() + (Body.GRAVITY - m.vy()) * Body.VERTICAL_DRAG);
		double farther = m.speed() == 0 ? 0 : 1 + m.push() / m.speed();
		return isOver(grid, m.x(), m.z(), lowest, highest) || isOver(grid, m.x() + farther * m.vx(), m.z() + farther * m.vz(), lowest, highest);
	}

	/** Whether a body whose middle is there is over such a block whose top is between these heights. */
	private static boolean isOver(Grid grid, double x, double z, double lowest, double highest) {
		for (int top = (int) Math.ceil(lowest - Walker.EPSILON); top <= highest + Walker.EPSILON; top++) {
			for (int cx = (int) Math.floor(x - Body.HALF_WIDTH); cx < x + Body.HALF_WIDTH; cx++) {
				for (int cz = (int) Math.floor(z - Body.HALF_WIDTH); cz < z + Body.HALF_WIDTH; cz++) {
					if (grid.cell(cx, top - 1, cz).isHot()) return true;
				}
			}
		}
		return false;
	}
}
