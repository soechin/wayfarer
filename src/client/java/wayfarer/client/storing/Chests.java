package wayfarer.client.storing;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.MobSight;
import wayfarer.core.observe.NearbyList;
import wayfarer.core.result.ToolResult;
import wayfarer.core.storing.ChestRules;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/** Reads from the world what the replies about a chest have to tell before it is open. Client thread only. */
final class Chests {
	/** Vanilla: how far from the player's body piglins get angry, to each side ({@code PiglinAi.PLAYER_ANGER_RANGE}). */
	private static final int PIGLINS_NEAR = 16;

	private Chests() {
	}

	static boolean is(BlockState state) {
		return state.is(Blocks.CHEST);
	}

	/** Why the chest must not be opened now, or null. */
	static ToolResult refusal(LocalPlayer player, BlockPos pos) {
		return ChestRules.refusal(BlockSurroundings.name(player.level(), pos), cover(player.level(), pos), piglins(player));
	}

	/** The position of the other half of a large chest, or null. */
	static BlockPos otherHalf(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		// It can be gone since it has been opened.
		return is(state) && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE ? ChestBlock.getConnectedBlockPos(pos, state) : null;
	}

	/** What keeps the lid shut, or null. Vanilla: on either half of a large chest it keeps both shut ({@code ChestBlock.combine}). */
	private static String cover(Level level, BlockPos pos) {
		return Stream.of(pos, otherHalf(level, pos)).filter(Objects::nonNull).filter(half -> ChestBlock.isChestBlockedAt(level, half))
			.map(BlockPos::above).map(above -> level.getBlockState(above).isRedstoneConductor(level, above) ? BlockSurroundings.name(level, above)
				: "a sitting cat at " + BlockSurroundings.text(above)).findFirst().orElse(null);
	}

	/**
	 * Those that would attack the player. Vanilla: only those that see them ({@code PiglinAi.angerNearbyPiglins}), and no young ones, which do
	 * not fight. Cost: one that is angry already or runs away would not care, but the client does not know that.
	 */
	private static List<String> piglins(LocalPlayer player) {
		return NearbyList.lines(player.getX(), player.getY(), player.getZ(), player.level().getEntitiesOfClass(Piglin.class,
			player.getBoundingBox().inflate(PIGLINS_NEAR), piglin -> piglin.isAlive() && piglin.isAdult() && piglin.canAttack(player)
				&& piglin.hasLineOfSight(player)).stream()
			.map(piglin -> new NearbyList.Thing(MobSight.id(piglin.getType()), piglin.getX(), piglin.getY(), piglin.getZ())).toList());
	}
}
