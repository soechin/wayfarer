package wayfarer.client.storing;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.Vec3;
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

	/** Why the chest must not be opened now, or null. */
	static ToolResult refusal(LocalPlayer player, BlockPos pos) {
		return ChestRules.refusal(BlockSurroundings.name(player.level(), pos), cover(player.level(), pos), piglins(player));
	}

	/** The position of the other half of a large chest, or null. */
	static BlockPos otherHalf(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE ? ChestBlock.getConnectedBlockPos(pos, state) : null;
	}

	/** What keeps the lid shut, or null. A barrel has none. */
	private static String cover(Level level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		return switch (state.getBlock()) {
			// Vanilla: on either half of a large chest it keeps both shut (ChestBlock.combine).
			case ChestBlock _ -> Stream.of(pos, otherHalf(level, pos)).filter(Objects::nonNull).filter(half -> ChestBlock.isChestBlockedAt(level, half))
				.map(BlockPos::above).map(above -> isSolid(level, above) ? BlockSurroundings.name(level, above)
					: "a sitting cat at " + BlockSurroundings.text(above)).findFirst().orElse(null);
			// Vanilla: a cat does not matter there (EnderChestBlock.useWithoutItem).
			case EnderChestBlock _ -> isSolid(level, pos.above()) ? BlockSurroundings.name(level, pos.above()) : null;
			case ShulkerBoxBlock _ -> inFront(level, pos, state.getValue(ShulkerBoxBlock.FACING));
			default -> null;
		};
	}

	private static boolean isSolid(Level level, BlockPos pos) {
		return level.getBlockState(pos).isRedstoneConductor(level, pos);
	}

	/**
	 * What is where the lid of a shulker box would go, or null, by the rule of vanilla ({@code ShulkerBoxBlock.canOpen}): it needs half a block
	 * that is empty, unless it is open already.
	 */
	private static String inFront(Level level, BlockPos pos, Direction side) {
		if (level.getBlockEntity(pos) instanceof ShulkerBoxBlockEntity box
			&& box.getAnimationStatus() != ShulkerBoxBlockEntity.AnimationStatus.CLOSED) return null;
		if (level.noCollision(Shulker.getProgressDeltaAabb(1, side, 0, 0.5F, Vec3.atBottomCenterOf(pos)).deflate(1.0E-6))) return null;
		// A fence below that place reaches into it.
		BlockPos front = pos.relative(side);
		return Stream.of(front, front.below()).filter(place -> !place.equals(pos) && !level.getBlockState(place).getCollisionShape(level, place).isEmpty())
			.findFirst().map(place -> BlockSurroundings.name(level, place)).orElse("something at " + BlockSurroundings.text(front));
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
