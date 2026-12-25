package wayfarer.core.attacking;

/**
 * What vanilla makes of a mob beyond the attributes with which all of its kind begin, and of which the server does not tell the client.
 *
 * @param id    its kind, without {@code minecraft:}
 * @param young whether it is not grown up
 * @param size  how big a slime, a magma cube or a phantom is; for all others it does not matter
 */
public record MobKind(String id, boolean young, int size) {
	/**
	 * What a blow of it does without a weapon, before difficulty and armor. Vanilla: {@code WitherSkeleton.finalizeSpawn}, {@code Phantom.updatePhantomSizeInfo},
	 * {@code Slime.setSize}, {@code MagmaCube.setSize} and {@code getAttackDamage}, {@code Hoglin.ageBoundaryReached}, {@code Zoglin.setBaby} and {@code
	 * Goat.ageBoundaryReached}. The smallest slimes hurt nobody ({@code AbstractCubeMob.canDealDamage}), but the smallest magma cubes do.
	 *
	 * @param usual the damage with which all of its kind begin
	 */
	public double damage(double usual) {
		return switch (id) {
			case "wither_skeleton" -> 4;
			case "phantom" -> 6 + size;
			case "slime" -> size > 1 ? size : 0;
			case "magma_cube" -> size + 2;
			case "hoglin", "zoglin" -> young ? 0.5 : usual;
			case "goat" -> young ? 1 : usual;
			default -> usual;
		};
	}
}
