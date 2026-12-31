package wayfarer.core.observe;

import wayfarer.core.result.Kv;

import java.util.List;

/**
 * When the last empty slot of the inventory is gone, so that the AI makes room before things are left lying around. It is told again only
 * after there has been an empty one. The client thread says how many there are, and the MCP threads take the news when they answer.
 */
public final class RoomNews implements News {
	private boolean full;
	/** Whether there has been an empty slot in this world since the AI was last told that there is none. */
	private boolean hadRoom;

	/** @param free how many slots are empty now */
	public synchronized void see(int free) {
		full = free == 0;
		if (!full) hadRoom = true;
	}

	/** The player has left the world; in the next one they have other things. */
	public synchronized void forget() {
		full = false;
		hadRoom = false;
	}

	/** {@inheritDoc} There is none when a slot is empty again by now. */
	@Override
	public synchronized List<String> take() {
		if (!full || !hadRoom) return List.of();
		hadRoom = false;
		return List.of(Kv.of("inventory_full").quote("hint", "make room with drop, chest or place_block").toString());
	}
}
