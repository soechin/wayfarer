package wayfarer.core.repairing;

/**
 * What the AI wants of a smithing table.
 *
 * @param item     what to change
 * @param template what to use up for that, such as {@code coast_armor_trim_smithing_template}
 * @param material what else to use up, such as {@code gold_ingot}
 * @param color    the trim material that this is, such as {@code gold}, or null if it is none
 */
public record SmithOrder(String item, String template, String material, String color) {
	/** Vanilla: a template for trims is called after its pattern and this ({@code pattern} and {@code template} of the {@code smithing_trim} recipes). */
	private static final String TRIMS = "_armor_trim_smithing_template";

	/** Whether the piece has the trim already that it would get. */
	boolean isOn(Piece piece) {
		return (template.replace(TRIMS, "") + ":" + color).equals(piece.trim());
	}
}
