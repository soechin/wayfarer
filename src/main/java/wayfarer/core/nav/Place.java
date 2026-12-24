package wayfarer.core.nav;

import java.util.ArrayList;
import java.util.List;

/**
 * A place to stand.
 *
 * @param pos    the block the feet are in: the open block above a full one, or a partial block itself
 * @param floor  the height of the feet
 * @param ground the block that holds the player up
 */
public record Place(Pos pos, double floor, Cell ground) {
	/** The place with feet in {@code pos}, a block that is {@code in} and has {@code below} under it, or null. */
	public static Place of(Pos pos, Cell in, Cell below) {
		if (in.kind() == Cell.Kind.OPEN) return below.top() == 1 ? new Place(pos, pos.y(), below) : null;
		return in.top() > 0 && in.top() < 1 ? new Place(pos, pos.y() + in.top(), in) : null;
	}

	/** The blocks above the floor that a body with its feet at height {@code feet} needs to be open, from the top down. */
	public List<Pos> room(double feet) {
		List<Pos> room = new ArrayList<>();
		for (int y = (int) Math.ceil(feet + Body.HEIGHT) - 1; y >= floor; y--) room.add(new Pos(pos.x(), y, pos.z()));
		return room;
	}
}
