package wayfarer.client.farming;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import wayfarer.client.mixin.FarmlandInvoker;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Ripeness;
import wayfarer.core.farming.Crop;
import wayfarer.core.farming.Field;
import wayfarer.core.farming.FieldArea;
import wayfarer.core.farming.FieldRules;
import wayfarer.core.farming.Soil;
import wayfarer.core.farming.Supplies;
import wayfarer.core.farming.Wish;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.Box;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** Looks at the ground of a field and at what grows on it. Client thread only. */
final class FieldLook {
	/**
	 * Design choice: how far from the field a fence gate can be to be tried as the one that leads into it, so that there can be a path between the field and its
	 * fence. Cost: of one farther away the AI learns only that no way leads to the field.
	 */
	private static final int GATE = 3;

	private final LocalPlayer player;
	private final Wish wish;
	/** What was harvested in each place, by its ground, and has not been planted again yet. */
	private final Map<Pos, Crop> owed;

	FieldLook(LocalPlayer player, Wish wish, Map<Pos, Crop> owed) {
		this.player = player;
		this.wish = wish;
		this.owed = owed;
	}

	/**
	 * @param ground the blocks that the crops stand on
	 * @param open   as for {@link Field}
	 */
	Field at(Box ground, Supplies supplies, Predicate<Pos> open) {
		return new Field(ground.blocks().map(this::place).toList(), supplies, open);
	}

	private Field.Place place(Pos ground) {
		Soil soil = soil(BlockSurroundings.at(ground));
		return new Field.Place(ground, soil, FieldRules.plan(soil, owed.get(ground), wish));
	}

	private Soil soil(BlockPos ground) {
		Level level = player.level();
		BlockState there = level.getBlockState(ground);
		BlockState on = level.getBlockState(ground.above());
		String crop = BlockSurroundings.id(on);
		return new Soil(BlockSurroundings.id(there), there.is(BlockTags.TURNS_INTO_FARMLAND), crop, on.isAir(),
			Crop.ofBlock(crop) != null && Ripeness.isRipe(on), hasLight(level, ground));
	}

	/** Whether a crop would hold there if the ground were farmland. All that grow on that ask for the same light. */
	private static boolean hasLight(Level level, BlockPos ground) {
		return BlockSurroundings.holds(level, Map.of(ground, Blocks.FARMLAND.defaultBlockState()), ground.above(), Blocks.WHEAT.defaultBlockState());
	}

	/** How many blocks of farmland are too far away from water to stay wet by it. */
	int dry(FieldArea area) {
		return (int) area.ground().blocks().map(BlockSurroundings::at).filter(this::isDry).count();
	}

	private boolean isDry(BlockPos ground) {
		return player.level().getBlockState(ground).is(Blocks.FARMLAND) && !FarmlandInvoker.wayfarer$isNearWater(player.level(), ground);
	}

	/** The closed fence gates in and beside the field, the nearest one to the player first. */
	List<BlockPos> gates(FieldArea area) {
		Box crops = area.crops();
		BlockPos from = new BlockPos(crops.x1() - GATE, crops.y1(), crops.z1() - GATE);
		BlockPos to = new BlockPos(crops.x2() + GATE, crops.y2(), crops.z2() + GATE);
		return BlockPos.betweenClosedStream(from, to).map(BlockPos::immutable).filter(this::isClosedGate)
			.sorted(Comparator.comparingDouble(gate -> gate.distSqr(player.blockPosition()))).toList();
	}

	private boolean isClosedGate(BlockPos pos) {
		BlockState state = player.level().getBlockState(pos);
		return state.getBlock() instanceof FenceGateBlock && !state.getValue(FenceGateBlock.OPEN);
	}
}
