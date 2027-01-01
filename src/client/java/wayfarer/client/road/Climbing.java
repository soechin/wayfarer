package wayfarer.client.road;

import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import wayfarer.client.control.Action;

import wayfarer.client.control.Ready;
import wayfarer.client.control.SmallThings;
import wayfarer.client.control.SneakInput;
import wayfarer.client.nav.Walking;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.client.world.PlayerMotion;
import wayfarer.core.control.WaitLimits;
import wayfarer.core.hud.HudText;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Edge;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Grid;
import wayfarer.core.nav.Keys;
import wayfarer.core.nav.Motion;
import wayfarer.core.nav.Pos;
import wayfarer.core.result.ErrorCode;
import wayfarer.core.result.ToolResult;

import java.util.List;

/**
 * Getting up a wall that is too high for a jump: the player places blocks under their own feet, jumps onto the wall, and takes the blocks away again from up
 * there, so that all is as it was before. When that does not work out, they come down again the same way. Cost: what the blocks drop lies at the foot of the
 * wall and is lost. Client thread only.
 */
public final class Climbing implements Action {
	private final LocalPlayer player;
	private final Pillar pillar;
	private final Pos foot;
	private final Pos top;
	private final int blocks;
	private final SmallThings doing = new SmallThings();
	/** Why the player does not get up, or null. */
	private ToolResult failed;
	/** Whether they cannot take the blocks away that are there. */
	private boolean leaves;
	/** How many ticks they have been in no place that belongs to the climb. */
	private int astray;

	/**
	 * @param pillar what the player has for it, with nothing placed yet
	 * @param foot   where they stand
	 * @param top    the neighboring place up on the wall
	 * @param blocks how many blocks they need under their feet to jump there
	 */
	public Climbing(LocalPlayer player, Pillar pillar, Pos foot, Pos top, int blocks) {
		this.player = player;
		this.pillar = pillar;
		this.foot = foot;
		this.top = top;
		this.blocks = blocks;
	}

	@Override
	public String doing() {
		return "climbing up to " + BlockSurroundings.text(BlockSurroundings.at(top));
	}

	@Override
	public Phrase title() {
		return HudText.WALKING.of(BlockSurroundings.text(BlockSurroundings.at(top)));
	}

	@Override
	public Work work() {
		return doing.running() == null ? null : doing.running().work();
	}

	@Override
	public ClientInput input() {
		return doing.input();
	}

	@Override
	public int maxTicks() {
		return WaitLimits.LONGEST_CALL;
	}

	/** The blocks that are still there after it has ended. */
	public List<Pos> left() {
		return pillar.blocks();
	}

	@Override
	public ToolResult tick() {
		doing.goOn();
		return doing.running() == null ? next() : null;
	}

	/** Begins with what comes next; answers the reply when that is nothing. */
	private ToolResult next() {
		Grid grid = Walking.sneaking(player);
		Pos place = Walking.place(player, grid);
		int placed = leaves ? 0 : pillar.blocks().size();
		if (player.onGround() && place.equals(top)) {
			if (placed == 0) return ToolResult.ok("OK");
			clear();
		} else if (player.onGround() && place.equals(foot.up(placed))) {
			if (failed != null && placed == 0) return failed;
			if (failed != null) lower();
			else if (placed < blocks) raise(place);
			else jump(grid, place);
		} else if (++astray > WaitLimits.LANDING) {
			return ToolResult.error(ErrorCode.STUCK, "something moved you off the way up");
		}
		return null;
	}

	private void raise(Pos place) {
		if (pillar.growth() == 0) {
			failed = ToolResult.error(ErrorCode.NO_ITEM, "you have no block for it any more");
			return;
		}
		doing.begin(pillar.raise(place), result -> {
			if (result.ok()) pillar.raised(place);
			else failed = result;
		});
	}

	private void jump(Grid grid, Pos place) {
		doing.begin(Ready.to(Walking.along(player, grid, Goal.at(top), place, List.of(top), true)), result -> {
			if (!result.ok()) failed = result;
		});
	}

	/** Takes away the highest block from up on the wall. In front of the edge, its corner would hide the lower one. */
	private void clear() {
		Direction out = Direction.getNearest(foot.x() - top.x(), 0, foot.z() - top.z(), null);
		doing.begin(Ready.to(new Leaning(player, top, out)), _ -> lower());
	}

	private void lower() {
		doing.begin(pillar.lower(), result -> {
			if (result.ok()) pillar.lowered();
			else leaves = true;
		});
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		doing.interrupt(why);
		return why.reply(doing(), ErrorCode.STUCK);
	}

	/** Sneaking to the edge of a place to see what is below beside it. The player looks back at the place, and does not fall off when they stop to sneak. */
	private static final class Leaning implements Action {
		private final LocalPlayer player;
		private final Pos place;
		private final Direction out;
		private final SneakInput input = new SneakInput();
		private int ticks;

		Leaning(LocalPlayer player, Pos place, Direction out) {
			this.player = player;
			this.place = place;
			this.out = out;
		}

		@Override
		public ClientInput input() {
			return input;
		}

		@Override
		public String doing() {
			return "going to the edge";
		}

		@Override
		public Phrase title() {
			return HudText.WALKING.of(BlockSurroundings.text(BlockSurroundings.at(place)));
		}

		@Override
		public int maxTicks() {
			return WaitLimits.BLOCKED;
		}

		/** {@inheritDoc} It also ends when the time is up, as for a player who was pushed off. */
		@Override
		public ToolResult tick() {
			player.setYRot(out.getOpposite().toYRot());
			BlockPos beyond = BlockSurroundings.at(place).relative(out);
			Motion motion = PlayerMotion.of(player);
			Keys keys = Edge.out(motion, place, BlockSurroundings.pos(beyond));
			input.walk(keys);
			return keys == Keys.NONE || ++ticks >= maxTicks() ? ToolResult.ok("OK") : null;
		}

		@Override
		public ToolResult interrupted(Interruption why) {
			return why.reply(doing(), ErrorCode.STUCK);
		}
	}
}
