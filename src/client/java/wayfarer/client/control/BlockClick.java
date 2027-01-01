package wayfarer.client.control;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.world.BlockChanges;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.Obstacle;
import wayfarer.client.world.OtherPlayers;
import wayfarer.client.world.Sight;
import wayfarer.core.control.LateScreen;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.NextStep;
import wayfarer.core.result.ToolResult;

import java.util.List;
import java.util.stream.Stream;

/**
 * One click with the use key on a block that does something by itself, such as a crafting table or a bed. One for each action, whose input
 * must press nothing or be a {@link RestInput}: with something in either hand, a sneaking player would use that on the block instead
 * ({@code MultiPlayerGameMode.performUseItemOn}). Client thread only.
 */
public final class BlockClick implements Click {
	private final LocalPlayer player;
	private final BlockPos pos;
	/** What the player calls the block, such as {@code the crafting table}. */
	private final String name;
	private final boolean opens;
	/** Whether the player has looked at the block for a tick. */
	private boolean looked;
	/** Whether the use key has been pressed on it. */
	private boolean pressed;

	/** @param opens whether it opens a screen, so that it waits until the player has closed theirs */
	public BlockClick(LocalPlayer player, BlockPos pos, String name, boolean opens) {
		this.player = player;
		this.pos = pos;
		this.name = name;
		this.opens = opens;
	}

	/** A point on the block to click on, where it goes one that no mob or the like is in front of, or null if the player cannot see or reach any. */
	public static BlockHitResult spot(LocalPlayer player, BlockPos pos) {
		Vec3 eye = player.getEyePosition();
		List<BlockHitResult> spots = Direction.stream().flatMap(side -> Sight.side(player, eye, pos, side).stream()).toList();
		Stream<BlockHitResult> edges = Direction.stream().flatMap(side -> Sight.edges(player, eye, pos, side).stream());
		return Stream.concat(spots.stream(), edges).filter(spot -> Obstacle.between(player, eye, spot.getLocation()) == null).findFirst()
			.orElse(spots.isEmpty() ? null : spots.getFirst());
	}

	/**
	 * The answer to a player who cannot click on the block there from where they stand, or null when they can. What it is does not depend on where that is.
	 *
	 * @param kind  as for {@link #impossible}
	 * @param there as for {@link #impossible}
	 */
	public static PlayerControl.Started refused(LocalPlayer player, BlockPos pos, String kind, boolean there) {
		return PlayerControl.Started.refused(() -> Hindrance.of(player, pos, there, impossible(player, pos, kind, there)));
	}

	/**
	 * Why the player cannot click on the block there, or null.
	 *
	 * @param kind  the kind of block they want, such as {@code bed}
	 * @param there whether there is one
	 */
	public static ToolResult impossible(LocalPlayer player, BlockPos pos, String kind, boolean there) {
		Sight sight = Sight.of(player, pos);
		ToolResult obstacle = sight.obstacle(player, pos, there);
		if (obstacle != null) return obstacle;
		if (!there) {
			String one = ("aeiou".indexOf(kind.charAt(0)) >= 0 ? "an " : "a ") + kind;
			return ToolResult.error(ErrorCode.CANNOT_REACH, "there is no " + kind + " at " + BlockSurroundings.text(pos) + ", but "
				+ BlockSurroundings.id(player.level().getBlockState(pos)), "name the position of " + one + ", or place one with place_block");
		}
		ToolResult untouchable = sight.untouchable(player, pos);
		return untouchable == null && spot(player, pos) == null ? Sight.tooFar(player, pos) : untouchable;
	}

	@Override
	public void click() {
		BlockHitResult spot = spot(player, pos);
		if (spot == null || opens && Hand.busyToOpen(player) != null) return;
		player.lookAt(EntityAnchorArgument.Anchor.EYES, spot.getLocation());
		// What they pressed in the last tick is what the server has heard by now.
		if (player.isShiftKeyDown() && player.input instanceof RestInput rest) {
			rest.letGo();
		} else if (looked) {
			((UseKey) Minecraft.getInstance()).wayfarer$use(pos, spot.getDirection());
			pressed = true;
		}
		looked = true;
	}

	@Override
	public boolean clicked() {
		return pressed && ((UseKey) Minecraft.getInstance()).wayfarer$used();
	}

	@Override
	public ToolResult blocked(ErrorCode code) {
		String busy = opens ? Hand.busyToOpen(player) : Hand.busy(player);
		return busy != null ? ToolResult.error(code, busy)
			: ToolResult.error(code, OtherPlayers.inTheWay(player, pos, name + " at " + BlockSurroundings.text(pos)), NextStep.PAST_WHO_IS_IN_FRONT);
	}

	@Override
	public LateScreen lateScreen() {
		return new LateScreen(lastSent());
	}

	@Override
	public int lastSent() {
		return ((BlockChanges) player.level()).wayfarer$lastSent();
	}

	@Override
	public int acknowledged() {
		return ((BlockChanges) player.level()).wayfarer$acknowledged();
	}
}
