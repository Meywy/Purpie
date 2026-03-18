package dev.meywy.purpie.utils

import net.minecraft.client.Minecraft
import org.slf4j.LoggerFactory

/**
 * Utility for party-related commands
 */
object PartyUtil {
	private val logger = LoggerFactory.getLogger("PartyUtil")
	
	/**
	 * Send /party kick command to kick a player from party
	 * 
	 * @param playerName The name of the player to kick
	 * @return true if command was sent successfully
	 */
	fun kickFromParty(playerName: String): Boolean {
		return try {
			val mc = Minecraft.getInstance()
			val player = mc.player ?: return false
			val networkHandler = player.connection ?: return false
			
			// Send /party kick command
			networkHandler.sendCommand("party kick $playerName")
			
			logger.debug("Sent /party kick $playerName command")
			true
		} catch (e: Exception) {
			logger.error("Error sending party kick command", e)
			false
		}
	}
}
