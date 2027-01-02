package wayfarer.core.picturing;

/** When a picture is taken: once everything in it is drawn, or after a while in any case. The game draws land that was out of sight only when the camera turns there. */
public final class Exposure {
	/** What a frame is good for. */
	public enum Frame {
		/** It is too early for the picture. */
		WAIT,
		/** Everything is in it. */
		COMPLETE,
		/** Something is missing, but it has taken too long. */
		INCOMPLETE
	}

	/**
	 * Design choice: for so many milliseconds everything has to be drawn. Vanilla finds what is behind a part of the land only when that part is drawn
	 * ({@code SectionOcclusionGraph}), so for a moment nothing seems to be missing. Measured in a village with a render distance of 16 chunks, in nine pictures from
	 * the eyes and from 30 to 60 blocks above them: such a moment took up to 38 ms at 120 frames per second and 101 ms at 10, which vanilla goes down to when nobody
	 * touches the keys for 10 minutes. Cost: each picture comes this much later.
	 */
	static final long STEADY_MS = 250;
	/**
	 * Design choice, in milliseconds. Measured in the same pictures: everything was drawn after 0.9 to 1.6 seconds where the camera had not looked before, most of which
	 * is the 0.75 seconds in which vanilla fades it in, and at once where it had. Cost: the player who watches does not see where they are for as long as this
	 * when something far away takes its time, and a slower computer needs several calls.
	 */
	public static final long LONGEST_MS = 5_000;

	/** When the first frame came, or -1. */
	private long began = -1;
	/** Since when everything has been drawn, or -1. */
	private long drawnSince = -1;

	/**
	 * A frame has been drawn.
	 *
	 * @param now   in milliseconds
	 * @param drawn whether nothing is missing in it, as far as the game knows
	 */
	public Frame frame(long now, boolean drawn) {
		if (began < 0) began = now;
		if (!drawn) drawnSince = -1;
		else if (drawnSince < 0) drawnSince = now;
		if (drawn && now - drawnSince >= STEADY_MS) return Frame.COMPLETE;
		return now - began >= LONGEST_MS ? Frame.INCOMPLETE : Frame.WAIT;
	}
}
