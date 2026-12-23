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
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.MobSight;
import wayfarer.core.observe.NearbyList;
import wayfarer.core.sleeping.SleepRules.Bed;

import java.util.List;
import java.util.stream.Stream;

/** Reads from the world what the replies about a bed have to tell. Client thread only. */
final class Beds {
	/**
	 * Vanilla: how far from the head of the bed a monster keeps the player from sleeping, to each side and up or down (literals in
	 * {@code ServerPlayer.startSleepInBed}).
	 */
	private static final int MONSTERS_ASIDE = 8;
	private static final int MONSTERS_ABOVE = 5;

	private Beds() {
	}

	/** The bed that has one of its halves at {@code pos}. */
	static Bed read(LocalPlayer player, BlockPos pos) {
		Level level = player.level();
		BlockState state = level.getBlockState(pos);
		AbstractBedBlock block = (AbstractBedBlock) state.getBlock();
		BlockPos other = pos.relative(AbstractBedBlock.getConnectedDirection(state));
		BlockPos head = state.getValue(AbstractBedBlock.PART) == BedPart.HEAD ? pos : other;
		// Vanilla: what the server asks for as well (ServerPlayer.freeAt).
		BlockPos cover = Stream.of(pos.above(), other.above()).filter(above -> level.getBlockState(above).isSuffocating(level, above))
			.findFirst().orElse(null);
		// Away from singleplayer the client is not told what beds do in a dimension, and takes the default, which is the rule of the overworld.
		BedRule rule = block.getBedRule(level, head);
		return new Bed(BlockSurroundings.name(level, pos), cover == null ? null : BlockSurroundings.name(level, cover), rule.canSetSpawn(level),
			rule.destroyOnLeave(), monsters(player, head));
	}

	/** Cost: zombified piglins matter only when they are angry at the player. The client does not know that, so they are always listed. */
	private static List<String> monsters(LocalPlayer player, BlockPos head) {
		AABB near = AABB.ofSize(Vec3.atBottomCenterOf(head), 2 * MONSTERS_ASIDE, 2 * MONSTERS_ABOVE, 2 * MONSTERS_ASIDE);
		return NearbyList.lines(player.getX(), player.getY(), player.getZ(), player.level().getEntitiesOfClass(Monster.class, near, Monster::isAlive)
			.stream().map(monster -> new NearbyList.Thing(MobSight.id(monster.getType()), monster.getX(), monster.getY(), monster.getZ())).toList());
	}
}
