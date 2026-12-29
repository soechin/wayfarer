package wayfarer.client.building;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import wayfarer.client.placing.Placing;
import wayfarer.client.world.BlockSurroundings;
import wayfarer.core.building.Aim;
import wayfarer.core.building.Clicks.Side;
import wayfarer.core.building.Clicks;
import wayfarer.core.nav.Pos;
import wayfarer.core.placing.WantedBlock;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.stream.Stream;

/** How clicks turn the block for one place. Vanilla alone decides that, and is asked once for each way to click and to look. Client thread only. */
final class Turning implements Clicks.Turn {
	/**
	 * A way to click.
	 *
	 * @param itself whether that is on what is in the place already
	 * @param way    to which side the side clicked on faces
	 * @param aim    null for all at once
	 */
	record Click(boolean itself, Pos way, boolean upper, Aim aim) {
	}

	/** How far from the middle of a side to try it, in each quarter: on which one the click is decides for example on which side a door has its hinge. */
	private static final double ASIDE = 0.25;
	/** How many parts of the horizon there are for {@link Aim}, in degrees. */
	private static final float PART = 22.5F;
	/** Looks of all kinds: more along the horizon than up or down, and the other way round. */
	private static final float[] PITCHES = {20, 60, -20, -60};
	private static final List<Vec3> LOOKS = looks();

	private final LocalPlayer player;
	private final Kind kind;
	private final Pos place;
	private final BlockState before;
	private final Predicate<BlockState> next;
	private final Map<Click, Boolean> known;

	/**
	 * @param before what is in the place now
	 * @param next   which blocks may come there
	 * @param known  what vanilla has answered before, for the same kind and the same blocks around the place
	 */
	Turning(LocalPlayer player, Kind kind, Pos place, BlockState before, Predicate<BlockState> next, Map<Click, Boolean> known) {
		this.player = player;
		this.kind = kind;
		this.place = place;
		this.before = before;
		this.next = next;
		this.known = known;
	}

	private static List<Vec3> looks() {
		List<Vec3> looks = new ArrayList<>();
		for (float pitch : PITCHES) for (float yaw = 0; yaw < 360; yaw += PART) looks.add(Vec3.directionFromRotation(pitch, yaw));
		return List.copyOf(looks);
	}

	@Override
	public boolean canCome(Side side) {
		return known(new Click(isItself(side), side.way(), false, null), () -> LOOKS.stream().filter(look -> sees(look, side))
			.anyMatch(look -> comes(side, false, look.x, look.y, look.z) || comes(side, true, look.x, look.y, look.z)));
	}

	@Override
	public boolean comes(Side side, boolean upper, double x, double y, double z) {
		return known(new Click(isItself(side), side.way(), upper, Aim.of(x, y, z)), () -> placed(side, upper, new Vec3(x, y, z)).anyMatch(next));
	}

	/** Whether a click on that point brings the block there as it is to stand, for a player who has the eyes at {@code eye}. */
	boolean brings(Vec3 eye, BlockHitResult hit) {
		return Placing.brings(player, eye, BlockSurroundings.at(place), kind.stack, hit, next);
	}

	/** The ways in which the block can stand there after a click on that side. */
	Stream<WantedBlock> ways(Side side) {
		return LOOKS.stream().filter(look -> sees(look, side)).flatMap(look -> Stream.of(false, true).flatMap(upper -> placed(side, upper, look))).map(kind::as).distinct();
	}

	private boolean known(Click click, BooleanSupplier asked) {
		Boolean before = known.get(click);
		if (before != null) return before;
		boolean now = asked.getAsBoolean();
		// Something can have come to the place by now, such as the block itself, and then the answer is another one.
		if (player.level().getBlockState(BlockSurroundings.at(place)) == this.before) known.put(click, now);
		return now;
	}

	private boolean isItself(Side side) {
		return side.block().equals(place);
	}

	private static boolean sees(Vec3 look, Side side) {
		return look.x * side.way().x() + look.y * side.way().y() + look.z * side.way().z() < 0;
	}

	/** What clicks on each quarter of the side, or on the upper or the lower ones, would put there. */
	private Stream<BlockState> placed(Side side, boolean upper, Vec3 look) {
		Pos way = side.way();
		BlockPos block = BlockSurroundings.at(side.block());
		Vec3 middle = Vec3.atCenterOf(block).add(isItself(side) ? Vec3.ZERO : new Vec3(way.x(), way.y(), way.z()).scale(0.5));
		List<Vec3> points = new ArrayList<>();
		for (double one : new double[] {-ASIDE, ASIDE}) {
			if (way.y() == 0) points.add(middle.add(way.x() == 0 ? one : 0, upper ? ASIDE : -ASIDE, way.z() == 0 ? one : 0));
			else for (double two : new double[] {-ASIDE, ASIDE}) points.add(middle.add(one, 0, two));
		}
		Direction face = Direction.getNearest(way.x(), way.y(), way.z(), Direction.UP);
		return points.stream().map(point -> Placing.imagined(player, kind.stack, new BlockHitResult(point, face, block, false), look, isItself(side)))
			.filter(state -> state != null);
	}
}
