package wayfarer.core.others;

import wayfarer.core.result.Kv;

import java.util.List;

/** When the AI hears that others have gone to bed: once in a night, and again when there are more of them than ever in it. */
public final class Bedtime {
	private long day = Long.MIN_VALUE;
	private int sleeping;
	private int needed;
	/** The most of whom the AI was to hear since that day began. */
	private int most;

	/**
	 * Takes note of what the server says about who sleeps.
	 *
	 * @param today    how many days are over. A night belongs to the day before it, and whoever sleeps through one wakes up on another
	 * @param sleeping how many others lie in bed now
	 * @param needed   with how many the night passes
	 */
	public void says(long today, int sleeping, int needed) {
		if (today != day) most = 0;
		day = today;
		this.sleeping = sleeping;
		this.needed = needed;
	}

	/** Whether the AI is to hear of them now. Only to be asked while the player is up: whoever lies in bed already has nothing to decide, but may get up before the others. */
	public boolean isNews(long today) {
		if (isOver(today) || sleeping <= most) return false;
		most = sleeping;
		return true;
	}

	/**
	 * The AI has not heard of them, because it was {@link #isOver over} before that. So whoever waits after that is news, also in the same night. Cost: when the AI
	 * had heard of fewer of them before, it hears of these once more.
	 */
	public void unheard() {
		most = 0;
	}

	/** Whether nobody waits in bed any more: all of them have got up, or the night is over. */
	public boolean isOver(long today) {
		return sleeping == 0 || today != day;
	}

	/** @param names those of them whom the player sees */
	public Matter matter(List<String> names) {
		return new Matter(Kv.of("player_to_bed").put("name", names.isEmpty() ? null : String.join(",", names)).put("sleeping", sleeping).put("needed", needed).toString(),
			"the night passes as soon as needed= players sleep; to be one of them, call sleep");
	}
}
