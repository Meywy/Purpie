package dev.meywy.purpie.utils

import net.minecraft.client.Minecraft
import org.slf4j.LoggerFactory

/**
 * Utility for detecting player location in Hypixel Skyblock
 */
object LocationUtil {
	private val logger = LoggerFactory.getLogger("LocationUtil")
	
	/**
	 * Check if player is currently in Dungeon Hub
	 * Uses scoreboard detection for reliability
	 * Strips color codes from scoreboard text before checking
	 * 
	 * @return true if in Dungeon Hub, false otherwise
	 */
	fun isDungeonHub(): Boolean {
		return try {
			val mc = Minecraft.getInstance()
			val level = mc.level ?: return false
			val scoreboard = level.scoreboard ?: return false
			
			// Check all objectives and their display names
			try {
				for (objective in scoreboard.objectives) {
					try {
						val displayName = objective.displayName.string
						val cleanedName = ColorUtil.stripColorCodes(displayName)
						
						logger.debug("Checking scoreboard objective: $cleanedName")
						
						if (cleanedName.contains("Dungeon Hub", ignoreCase = true)) {
							logger.info("Detected Dungeon Hub via scoreboard")
							return true
						}
					} catch (e: Exception) {
						logger.debug("Error processing objective display name", e)
						continue
					}
				}
			} catch (e: Exception) {
				logger.debug("Error iterating scoreboard objectives", e)
			}
			
			// Fallback: check player position or other indicators
			// This is a simple heuristic - in real scenarios you might check NBT data or chat messages
			logger.debug("Dungeon Hub not detected via scoreboard")
			false
		} catch (e: Exception) {
			logger.error("Error checking Dungeon Hub location", e)
			false
		}
	}
}
