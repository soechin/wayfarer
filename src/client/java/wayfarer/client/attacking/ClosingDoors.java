package wayfarer.client.attacking;

import net.minecraft.client.player.ClientInput;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import wayfarer.client.breaking.Tools;
import wayfarer.client.control.Action;
import wayfarer.client.road.Hurdles;
import wayfarer.core.hud.Phrase;
import wayfarer.core.nav.Goal;
import wayfarer.core.nav.Way;
import wayfarer.core.result.ToolResult;

import java.util.function.BooleanSupplier;

/**
 * A fight with all that belongs to it, and then closing the doors that the player has opened on the way and that are still open. That comes last, because what the
 * mobs have dropped can lie behind them. The reply names what stays open and the blocks that the player has left. Client thread only.
 */
final class ClosingDoors implements Action {
	private final Action first;
	private final Hurdles hurdles;
	private final BooleanSupplier inPeace;
	/** The reply of the fight once that is over, or null before. */
	private ToolResult done;

	/** @param inPeace whether nothing is after the player any more, once the fight is over */
	ClosingDoors(Action first, Hurdles hurdles, BooleanSupplier inPeace) {
		this.first = first;
		this.hurdles = hurdles;
		this.inPeace = inPeace;
	}

	@Override
	public String doing() {
		return first.doing();
	}

	@Override
	public Phrase title() {
		return first.title();
	}

	@Override
	public String howFar() {
		return done == null ? first.howFar() : null;
	}

	@Override
	public Phrase quickMove() {
		return done == null ? first.quickMove() : null;
	}

	@Override
	public Entity foe() {
		return done == null ? first.foe() : null;
	}

	@Override
	public Work work() {
		return done == null ? first.work() : null;
	}

	@Override
	public Way way() {
		return done == null ? first.way() : null;
	}

	@Override
	public Goal toward() {
		return done == null ? first.toward() : null;
	}

	@Override
	public boolean weighsShots() {
		return done == null && first.weighsShots();
	}

	/** Once the fight is over, there can be blocks to take away again. */
	@Override
	public boolean spares(ItemStack stack) {
		return done == null ? first.spares(stack) : !Tools.isTool(stack);
	}

	@Override
	public void afterAnAside() {
		if (done == null) first.afterAnAside();
	}

	@Override
	public ClientInput input() {
		return done == null ? first.input() : hurdles.input();
	}

	/** The first one may have no end of its own. */
	@Override
	public int maxTicks() {
		return (int) Math.min(Integer.MAX_VALUE, (long) first.maxTicks() + Hurdles.CLOSING_TICKS);
	}

	@Override
	public boolean outlasts(Interruption why) {
		return done == null && first.outlasts(why);
	}

	@Override
	public ToolResult tick() {
		if (done == null) {
			done = first.tick();
			if (done == null) return null;
			hurdles.stop();
		}
		return inPeace.getAsBoolean() && hurdles.goesBackToClose() ? null : hurdles.left().addedTo(done);
	}

	@Override
	public ToolResult interrupted(Interruption why) {
		hurdles.stop();
		return hurdles.left().addedTo(done == null ? first.interrupted(why) : done);
	}
}
