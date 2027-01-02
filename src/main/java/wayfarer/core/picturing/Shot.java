package wayfarer.core.picturing;

import wayfarer.core.observe.Sky;
import wayfarer.core.result.Kv;

/**
 * What the reply says about a picture.
 *
 * @param player   the block in which the player stands
 * @param view     from where it is taken
 * @param above    whether that is above the player, and not from their eyes
 * @param sky      null outside the overworld
 * @param loaded   whether the game knows the block in the middle
 * @param complete whether all the land in it is drawn
 */
public record Shot(String player, View view, boolean above, Sky sky, boolean loaded, boolean complete) {
	public String text() {
		return Kv.of("OK").put("pos", player).put("camera", above ? view.place() : null).put("dir", view.direction()).put("dist", Math.round(view.distance()))
			.put("time", sky == null ? null : sky.time()).put("weather", sky == null ? null : sky.weather())
			.put("not_loaded", loaded ? null : true).put("incomplete", complete ? null : true).quote("hint", hint()).toString();
	}

	private String hint() {
		if (!loaded) return "the game has not loaded the block in the middle of the picture: go closer to it with goto, then call take_picture again";
		return complete ? null : "parts of the land are missing in the picture: call take_picture again with the same arguments";
	}
}
