package wayfarer.client.sleeping;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.attribute.BedRule;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractBedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.world.BlockSearch;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.MobSight;
import wayfarer.core.observe.NearbyList;
import wayfarer.core.sleeping.SleepRules;
import wayfarer.core.sleeping.SleepRules.Bed;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/** Reads from the world what the replies about a bed have to tell. Client thread only. */
final class Beds {
	private Beds() {
	}

	/** Whether the player is near enough to one of the halves of the bed there to lie down in it. */
	static boolean isBeside(LocalPlayer player, BlockPos pos) {
		return Stream.of(pos, other(player.level(), pos))
			.map(half -> Vec3.atBottomCenterOf(half).subtract(player.position())).anyMatch(way -> SleepRules.isBeside(way.x, way.y, way.z));
	}

	/** The other half of the bed there. */
	private static BlockPos other(Level level, BlockPos pos) {
		return pos.relative(AbstractBedBlock.getConnectedDirection(level.getBlockState(pos)));
	}

	/** The block that leaves no room above the bed there, or null. Vanilla: what the server asks for as well ({@code ServerPlayer.freeAt}). */
	private static BlockPos cover(Level level, BlockPos pos) {
		return Stream.of(pos.above(), other(level, pos).above()).filter(above -> level.getBlockState(above).isSuffocating(level, above)).findFirst().orElse(null);
	}

	/**
	 * The nearest bed besides the one at {@code pos} in which nobody sleeps and that has room above it, such as {@code blue_bed at 4,5,6}, or null when there is
	 * none near.
	 */
	static String nearestFree(LocalPlayer player, BlockPos pos) {
		Level level = player.level();
		return BlockSearch.all(level, player.blockPosition(), SleepRules.OTHER_BEDS, state -> state.getBlock() instanceof AbstractBedBlock && !state.getValue(AbstractBedBlock.OCCUPIED))
			.stream().filter(bed -> !bed.equals(pos) && !other(level, bed).equals(pos) && cover(level, bed) == null)
			.min(Comparator.comparingDouble(bed -> bed.distToCenterSqr(player.position()))).map(bed -> BlockSurroundings.name(level, bed)).orElse(null);
	}

	/** The bed that has one of its halves at {@code pos}. */
	static Bed read(LocalPlayer player, BlockPos pos) {
		Level level = player.level();
		BlockState state = level.getBlockState(pos);
		AbstractBedBlock block = (AbstractBedBlock) state.getBlock();
		BlockPos head = state.getValue(AbstractBedBlock.PART) == BedPart.HEAD ? pos : other(level, pos);
		BlockPos cover = cover(level, pos);
		// Away from singleplayer the client is not told what beds do in a dimension, and takes the default, which is the rule of the overworld.
		BedRule rule = block.getBedRule(level, head);
		return new Bed(BlockSurroundings.name(level, pos), cover == null ? null : BlockSurroundings.name(level, cover), rule.canSetSpawn(level),
			rule.destroyOnLeave(), monsters(player, head));
	}

	/** Cost: zombified piglins matter only when they are angry at the player. The client does not know that, so they are always listed. */
	private static List<String> monsters(LocalPlayer player, BlockPos head) {
		AABB near = AABB.ofSize(Vec3.atBottomCenterOf(head), 2 * SleepRules.MONSTERS_ASIDE, 2 * SleepRules.MONSTERS_ABOVE,
			2 * SleepRules.MONSTERS_ASIDE);
		return NearbyList.lines(player.getX(), player.getY(), player.getZ(), player.level().getEntitiesOfClass(Monster.class, near, Monster::isAlive)
			.stream().map(monster -> new NearbyList.Thing(MobSight.id(monster.getType()), monster.getX(), monster.getY(), monster.getZ())).toList());
	}
}
