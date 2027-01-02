package wayfarer.core.result;

/**
 * A picture that a reply shows to the AI beside its text.
 *
 * @param mimeType the kind of the file, such as {@code image/jpeg}
 * @param base64   the file itself, as MCP sends it
 */
public record Picture(String mimeType, String base64) {
}
