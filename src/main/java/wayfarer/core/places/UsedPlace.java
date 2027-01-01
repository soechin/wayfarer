package wayfarer.core.places;

import wayfarer.core.control.WaitLimits;
import wayfarer.core.nav.Pos;
import wayfarer.core.observe.BlockPlace;
import wayfarer.core.observe.Compass;
import wayfarer.core.observe.Coords;
import wayfarer.core.result.Kv;

import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * A block that the player has used, whether the AI or the user had them do it, as it was then.
 *
 * @param block     its id
 * @param dimension the id of the one in which it is
 * @param pos       null for an ender chest that is gone: what was in it is in every other one
 * @param otherHalf the position of the other half of a large chest, or null
 * @param spawn     whether the player comes back to life there after they have died
 * @param cameOut   where the player came out the last time that they went through this portal, or null
 * @param contents  what was in it, or null for everything that is no chest
 * @param used      the game time, in ticks
 */
public record UsedPlace(String block, String dimension, Pos pos, Pos otherHalf, boolean spawn, BlockPlace cameOut, Contents contents, long used) {
	private static final String ENDER_CHEST = "ender_chest";
	/** What the tools call everything that keeps things, whatever its id is. */
	private static final String CHEST = "chest";

	/** A block with a screen of its own, such as a crafting table. */
	public static UsedPlace station(String block, BlockPlace at, long used) {
		return new UsedPlace(block, at.dimension(), pos(at), null, false, null, null, used);
	}

	/** A chest. {@code otherHalf} is null for a single one. */
	public static UsedPlace chest(String block, BlockPlace at, Pos otherHalf, Contents contents, long used) {
		return new UsedPlace(block, at.dimension(), pos(at), otherHalf, false, null, contents, used);
	}

	/** A bed, or whatever else the player comes back to life at from then on. */
	public static UsedPlace bed(String block, BlockPlace at, long used) {
		return new UsedPlace(block, at.dimension(), pos(at), null, true, null, null, used);
	}

	/** A portal. {@code cameOut} is null for one that the player has only come out of. */
	public static UsedPlace portal(String block, BlockPlace at, BlockPlace cameOut, long used) {
		return new UsedPlace(block, at.dimension(), pos(at), null, false, cameOut, null, used);
	}

	private static Pos pos(BlockPlace at) {
		return new Pos(at.x(), at.y(), at.z());
	}

	/** Whether it is this block or the other half of it that is there. */
	boolean isAt(String dimension, Pos there) {
		return this.dimension.equals(dimension) && (there.equals(pos) || there.equals(otherHalf));
	}

	/** Whether the two cannot both be there, so that the later one is what counts. All ender chests have the same in them, so one of them is enough. */
	boolean isInsteadOf(UsedPlace other) {
		if (isEnderChest() || other.isEnderChest()) return block.equals(other.block);
		return Stream.of(pos, otherHalf).filter(Objects::nonNull).anyMatch(half -> other.isAt(dimension, half));
	}

	private boolean isEnderChest() {
		return block.equals(ENDER_CHEST);
	}

	/** What is still true when the block is gone, or null when that is nothing. */
	UsedPlace gone() {
		return isEnderChest() ? new UsedPlace(block, dimension, null, null, false, null, contents, used) : null;
	}

	/** The same without being the place where the player comes back to life. */
	UsedPlace withoutSpawn() {
		return new UsedPlace(block, dimension, pos, otherHalf, false, cameOut, contents, used);
	}

	/** The same with only these items of what was in it. */
	UsedPlace only(List<String> items) {
		return new UsedPlace(block, dimension, pos, otherHalf, spawn, cameOut, contents.only(items), used);
	}

	/** The same with what is still true of how it was before: to come out of a portal does not change where it leads. */
	UsedPlace after(UsedPlace before) {
		return cameOut != null || !before.block.equals(block) ? this : new UsedPlace(block, dimension, pos, otherHalf, spawn, before.cameOut, contents, used);
	}

	/** Whether the AI means a block with this id when it says {@code kind}: that id, or how it ends, such as {@code bed} for every color. */
	public static boolean isKind(String block, String kind) {
		return block.equals(kind) || block.endsWith("_" + kind);
	}

	/** Whether the AI means this place with {@code kind}. */
	boolean isOf(String kind) {
		return isKind(block, kind) || kind.equals(CHEST) && contents != null;
	}

	/** The line that tells the AI of it. */
	String line(Here here) {
		Kv line = Kv.of(block);
		if (pos != null) {
			line.put("pos", text(pos)).put("other_half", otherHalf == null ? null : text(otherHalf));
			if (here.isIn(dimension)) line.put("dir", Compass.toward(pos.x() - here.pos().x(), pos.z() - here.pos().z())).put("dist", Math.round(here.pos().straight(pos)));
			else line.put("dim", dimension);
		}
		line.put("spawn", spawn ? true : null);
		if (cameOut != null) line.put("leads_to", cameOut.dimension()).put("came_out", Coords.block(cameOut.x(), cameOut.y(), cameOut.z()));
		if (contents != null) line.put("chest_free", contents.free()).put("items", contents.text());
		return line.put("ago", Math.max(0, here.now() - used) / WaitLimits.SECOND + "s").toString();
	}

	private static String text(Pos pos) {
		return pos.x() + "," + pos.y() + "," + pos.z();
	}
}
