package wayfarer.client.dropping;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.world.ItemFlight;

import java.util.stream.DoubleStream;

/**
 * Works out where an item comes to rest that the player throws from where they stand. Vanilla: how it starts is in
 * {@code LivingEntity.createItemStackToDrop}, how it goes on in {@link ItemFlight}.
 *
 * <p>Cost: it ends where it meets water, although it floats on from there.
 */
final class Flight {
	/** Vanilla: {@code createItemStackToDrop}, as are the next two. */
	private static final double BELOW_EYES = 0.3;
	private static final double SPEED = 0.3;
	private static final double LIFT = 0.1;
	/**
	 * Vanilla: up to 0.1 more or less lift, the difference of two random numbers, so mostly little. Design choice: counts on up to 0.05, with
	 * which the player can still throw something up a stairway that they have dug. Derived: 0.5 * 0.5 / 2 = 12.5% of all throws have less
	 * lift than that. Cost: those can fall short of an edge or a step and come back. The push to the side, of 0.02 at most, is left out.
	 */
	private static final double CHANCE = 0.05;
	/** Vanilla: the player can pick it up after 40 ticks ({@code createItemStackToDrop}). What still moves then has fallen far or slides on ice. */
	private static final int MAX_TICKS = 40;
	/**
	 * Design choice: a quarter of a block more, for the push to the side and because the player hardly ever stands quite still. Cost:
	 * refuses some places that would do. Half a block would refuse a stairway.
	 */
	private static final double MARGIN = 0.25;

	private final Level level;
	private final Vec3 hand;
	private final AABB pickup;

	Flight(LocalPlayer player) {
		level = player.level();
		hand = player.getEyePosition().subtract(0, BELOW_EYES, 0);
		pickup = ItemFlight.pickup(player).inflate(MARGIN, 0, MARGIN);
	}

	/** The point from which it is thrown. */
	Vec3 hand() {
		return hand;
	}

	/** Where it comes to rest without any chance in it. */
	Vec3 end(Vec3 look) {
		return end(look, 0);
	}

	/** Whether the player would pick it up again. What falls into lava burns before that. */
	boolean comesBack(Vec3 look) {
		return DoubleStream.of(-CHANCE, 0, CHANCE).mapToObj(chance -> end(look, chance))
			.anyMatch(end -> ItemFlight.from(end, Vec3.ZERO).box().intersects(pickup) && !level.getBlockState(BlockPos.containing(end)).is(Blocks.LAVA));
	}

	private Vec3 end(Vec3 look, double chance) {
		ItemFlight item = ItemFlight.from(hand, look.scale(SPEED).add(0, LIFT + chance, 0));
		for (int tick = 0; tick < MAX_TICKS; tick++) {
			item = item.next(level);
			if (item.inFluid(level) || item.lies()) break;
		}
		return item.at();
	}
}
