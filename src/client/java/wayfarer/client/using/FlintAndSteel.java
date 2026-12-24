package wayfarer.client.using;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.portal.PortalShape;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.control.SneakInput;
import wayfarer.client.control.UseKey;
import wayfarer.client.mixin.FireBlockInvoker;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Sight;
import wayfarer.core.placing.PlaceRules;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;
import wayfarer.core.using.FireRules;

import java.util.Comparator;

/** Lights a fire, or the nether portal in whose frame it is lit. */
record FlintAndSteel() implements Use {
	/**
	 * Vanilla ({@code FireBlock.tick}): fire comes to the empty places up to so far from it to a side, below and above, where something
	 * beside them burns.
	 */
	private static final int ASIDE = 1;
	private static final int BELOW = 1;
	private static final int ABOVE = 4;

	@Override
	public Aim aim(LocalPlayer player, BlockPos pos) {
		Vec3 eye = SneakInput.eyes(player);
		BlockHitResult side = Beside.side(player, eye, pos, beside -> !isLitItself(beside));
		ToolResult hidden = Sight.hidden(player, eye, pos, side != null);
		if (hidden != null) return Aim.no(hidden);
		BlockState lit = lit(player.level(), pos);
		boolean holds = BaseFireBlock.canBePlacedAt(player.level(), pos, player.getDirection());
		PlaceRules.Place place = Beside.place(player, pos, !player.level().getBlockState(pos).isAir(), lit, holds);
		ToolResult refused = Beside.refusal(player, pos, place);
		if (refused != null) return Aim.no(refused);
		BlockPos burns = spreadsTo(player.level(), pos);
		ToolResult rule = FireRules.refusal(BlockSurroundings.id(lit), burns == null ? null : BlockSurroundings.name(player.level(), burns));
		if (rule != null) return Aim.no(rule);
		// A portal comes without a fire, which would burn whoever is there.
		boolean burnsSomeone = !lit.is(Blocks.NETHER_PORTAL) && place.mobInside();
		return new Aim(burnsSomeone ? null : side.getLocation(), null);
	}

	@Override
	public boolean press(LocalPlayer player, BlockPos pos) {
		BlockHitResult met = Sight.met(player, ClipContext.Fluid.NONE);
		if (!Beside.leadsTo(pos, met) || isLitItself(player.level().getBlockState(met.getBlockPos()))) return false;
		((UseKey) Minecraft.getInstance()).wayfarer$use(met.getBlockPos(), met.getDirection());
		return true;
	}

	@Override
	public void tell(Kv reply, LocalPlayer player, Result result) {
		reply.put("now", BlockSurroundings.id(result.now()));
	}

	/** Whether a click on the block lights the block itself, and no fire beside it. Vanilla: {@code FlintAndSteelItem.useOn}. */
	private static boolean isLitItself(BlockState block) {
		return CampfireBlock.canLight(block) || CandleBlock.canLight(block) || CandleCakeBlock.canLight(block);
	}

	/** What is at {@code pos} once it is lit: a fire, or at once a nether portal. Vanilla: {@code BaseFireBlock.onPlace}. */
	private static BlockState lit(Level level, BlockPos pos) {
		boolean here = level.dimension() == Level.OVERWORLD || level.dimension() == Level.NETHER;
		boolean portal = here && PortalShape.findEmptyPortalShape(level, pos, Direction.Axis.X).isPresent();
		return portal ? Blocks.NETHER_PORTAL.defaultBlockState() : BaseFireBlock.getState(level, pos);
	}

	/** The nearest block that burns so that fire at {@code pos} comes to it or beside it, or null. */
	private static BlockPos spreadsTo(Level level, BlockPos pos) {
		FireBlockInvoker fire = (FireBlockInvoker) Blocks.FIRE;
		return BlockPos.betweenClosedStream(pos.offset(-ASIDE, -BELOW, -ASIDE), pos.offset(ASIDE, ABOVE, ASIDE)).filter(level::isEmptyBlock)
			.flatMap(empty -> Direction.stream().map(empty::relative)).filter(beside -> fire.wayfarer$canBurn(level.getBlockState(beside)))
			.min(Comparator.comparingDouble(pos::distSqr)).orElse(null);
	}
}
