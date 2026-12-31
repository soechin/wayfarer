package wayfarer.core.penning;

/**
 * What the player does next to bring an animal into a pen. It goes by what is there now, and not by what they have done, so that whatever comes in between does
 * not matter, and a new call goes on where the last one has ended.
 */
public final class PenPlan {
	public enum Next {
		/** Go to an animal and put it on the lead. */
		FETCH,
		/** Go to the place before the gate on the side where the player is, with the animal if that is on the lead. */
		TO_GATE,
		/** Press against the closed gate in its middle, so that nothing gets past the player once it opens, and wait there for a good moment. */
		PRESS,
		/** Lead the animal to where it comes to the gate from, once the player is in the pen. */
		LEAD_AROUND,
		OPEN,
		/** Go in through the open gate, and leave the animal on the lead outside for now. */
		GO_IN,
		/** Stand in the pen where the lead draws the animal right up to the closed gate, and open it for the animal. */
		WELCOME,
		/** Go on into the pen until the animal is in as well. */
		LEAD_IN,
		/** Go out through the open gate. */
		GO_OUT,
		CLOSE,
		/** Lead the animal away from the closed gate, and take it off the lead. */
		UNTIE,
		/** Nothing more: the player is outside of the closed gate, or gives up behind it. */
		NOTHING
	}

	/**
	 * What is there now.
	 *
	 * @param led     whether the animal is on the player's lead
	 * @param animal  whether the animal is in the pen
	 * @param at      whether it is right at the gate, see {@link Gate#isAt}, and nothing speaks against leading it in
	 * @param player  whether the player is in the pen
	 * @param open    whether the gate is open
	 * @param before  whether the player stands before it, see {@link Gate#isBefore}, or in it
	 * @param ready   whether they touch it, see {@link Gate#isSnug}, and the moment is good to open it
	 * @param astray  whether the lead does not draw it to the gate from where it is, as when it stands around a corner of the fence
	 * @param givenUp whether something has gone wrong, so that nothing is left to do but to close the gate
	 */
	public record Facts(boolean led, boolean animal, boolean at, boolean player, boolean open, boolean before, boolean ready, boolean astray, boolean givenUp) {
	}

	private PenPlan() {
	}

	public static Next next(Facts now) {
		if (now.givenUp()) return now.open() ? Next.CLOSE : Next.NOTHING;
		if (now.led()) return now.player() ? inside(now) : outside(now);
		if (now.player()) return through(now, Next.GO_OUT);
		if (now.open()) return Next.CLOSE;
		return now.animal() ? Next.NOTHING : Next.FETCH;
	}

	/**
	 * What the player outside does with an animal on the lead: they go in once it comes to the gate from where it is, or when it is in the pen already. Whoever has
	 * opened the gate for that stands before it, so one that is open while they are somewhere else is closed first.
	 */
	private static Next outside(Facts now) {
		boolean goesIn = now.animal() || !now.astray();
		if (now.open() && !(goesIn && now.before())) return Next.CLOSE;
		return goesIn ? through(now, Next.GO_IN) : Next.LEAD_AROUND;
	}

	/** What the player in the pen does with an animal on the lead. The gate is open for it only while it is right there and fills it. When it does not come there, they go out to it. */
	private static Next inside(Facts now) {
		if (now.animal()) return now.open() ? Next.CLOSE : Next.UNTIE;
		if (now.astray()) return through(now, Next.GO_OUT);
		if (!now.open()) return Next.WELCOME;
		return now.at() ? Next.LEAD_IN : Next.CLOSE;
	}

	/** How to get through the gate, from either side: up to it, then open it, and then {@code on}. */
	private static Next through(Facts now, Next on) {
		if (now.open()) return on;
		if (now.ready()) return Next.OPEN;
		return now.before() ? Next.PRESS : Next.TO_GATE;
	}
}
