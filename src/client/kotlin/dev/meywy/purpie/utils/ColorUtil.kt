package dev.meywy.purpie.utils

/**
 * Utility for handling Minecraft color codes
 * Minecraft uses § (section symbol) followed by a hex digit to color text
 */
object ColorUtil {
	/**
	 * Strip Minecraft color codes from a string
	 * Removes all §X patterns where X is any character (color code or formatting code)
	 * 
	 * @param text The text potentially containing color codes
	 * @return Text with all Minecraft color codes removed
	 */
	fun stripColorCodes(text: String): String {
		// Replace all §X patterns with empty string
		// § is the Minecraft color code prefix, followed by any character (0-9, a-f, k-o, r)
		return text.replace("§.".toRegex(), "")
	}
}
