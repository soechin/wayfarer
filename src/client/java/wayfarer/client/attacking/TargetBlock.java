package wayfarer.client.attacking;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.level.block.ChorusFlowerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.attacking.Bow.Mark;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Names;
import wayfarer.client.world.Sight;
import wayfarer.core.hud.Phrase;
import wayfarer.core.result.Kv;
import wayfarer.core.result.ToolResult;
import wayfarer.core.shooting.ShotRules;

import java.util.List;

/** A block, such as a button that an arrow presses. */
final class TargetBlock implements Target {
	/** Vanilla: an arrow sticks out of the block that it has hit by 0.05 blocks ({@code AbstractArrow.onHitBlock}). Derived: twice that is surely near enough. */
	private static final double STICKS_OUT = 0.1;

	private final LocalPlayer player;
	private final BlockPos pos;
	/** What was there when the last arrow was shot. */
	private BlockState before;
	/** The arrows that stuck there already. */
	private List<AbstractArrow> old;

	TargetBlock(LocalPlayer player, BlockPos pos) {
		this.player = player;
		this.pos = pos;
		shot();
	}

	/** What changes by itself before that is no hit. */
	@Override
	public void shot() {
		before = player.level().getBlockState(pos);
		old = arrows();
	}

	@Override
	public String name() {
		return BlockSurroundings.id(before) + " at " + BlockSurroundings.text(pos);
	}

	@Override
	public Phrase title() {
		return Names.of(before);
	}

	@Override
	public ToolResult refusal() {
		if (BlockSurroundings.nothing(player.level(), pos)) return ShotRules.gone(name());
		return ShotRules.block(BlockSurroundings.id(before), BlockSurroundings.text(pos));
	}

	/** An arrow flies through a button and the like and hits what is behind, but counts for them as long as it sticks there in their place. */
	@Override
	public Mark mark() {
		AABB box = Sight.box(player, pos);
		return new Mark(null, box, Vec3.ZERO, path -> path.block() != null
			&& (path.block().getBlockPos().equals(pos) || box.inflate(STICKS_OUT).contains(path.block().getLocation()))
			&& (before.getBlock() instanceof ChorusFlowerBlock || !path.harmsItsEnd(player.level()))
			&& path.met().stream().allMatch(one -> MobFacts.mayBeShot(player, one, null)));
	}

	/** Whether it is another one now, or another arrow sticks in it. */
	@Override
	public boolean isHit() {
		return !player.level().getBlockState(pos).equals(before) || !old.containsAll(arrows());
	}

	/** Those that stick in it. */
	private List<AbstractArrow> arrows() {
		return player.level().getEntitiesOfClass(AbstractArrow.class, Sight.box(player, pos).inflate(STICKS_OUT),
			arrow -> arrow.position().equals(new Vec3(arrow.xo, arrow.yo, arrow.zo)));
	}

	@Override
	public Kv hit(int shots) {
		return ShotRules.hit(BlockSurroundings.id(before), BlockSurroundings.text(pos), BlockSurroundings.described(player.level().getBlockState(pos)), null, shots,
			Bow.arrows(player));
	}
}
