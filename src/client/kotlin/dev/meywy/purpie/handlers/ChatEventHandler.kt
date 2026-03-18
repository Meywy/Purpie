package dev.meywy.purpie.handlers

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.PlayerChatMessage
import net.minecraft.network.chat.ChatType
import net.minecraft.client.multiplayer.chat.ChatListener
import java.time.Instant
import com.mojang.authlib.GameProfile
import dev.meywy.purpie.utils.ColorUtil
import org.slf4j.LoggerFactory

/**
 * Handles chat events including party join detection
 */
object ChatEventHandler {
	private val logger = LoggerFactory.getLogger("ChatEventHandler")
	
	// Regex pattern for party join messages
	// Pattern: "Party Finder > PlayerName joined the dungeon group! (Class Level)"
	// Will strip color codes before matching
	private val partyJoinPattern = "^Party Finder > (.+?) joined the dungeon group!".toRegex()
	
	private var chatJoinCallback: ((String) -> Unit)? = null
	
	/**
	 * Register a listener for party join messages
	 * 
	 * @param callback Function called with player name when party join detected
	 */
	fun registerChatListener(callback: (String) -> Unit) {
		this.chatJoinCallback = callback
		
		// Register Fabric chat event listener
		// Signature: (Component, PlayerChatMessage?, GameProfile?, ChatType.Bound?, Instant?)
		ClientReceiveMessageEvents.CHAT.register { message, chatMessage, profile, chatType, instant ->
			processChatMessage(message)
		}
		
		logger.info("Chat listener registered for party join detection")
	}
	
	/**
	 * Process incoming chat message and check for party joins
	 * Strips color codes before pattern matching
	 */
	private fun processChatMessage(component: Component) {
		try {
			val message = component.string
			// Strip Minecraft color codes (§X patterns) before matching
			val cleanedMessage = ColorUtil.stripColorCodes(message)
			
			val match = partyJoinPattern.find(cleanedMessage)
			if (match != null) {
				val playerName = match.groupValues[1].trim()
				logger.debug("Detected party join: $playerName")
				
				chatJoinCallback?.invoke(playerName)
			}
		} catch (e: Exception) {
			logger.error("Error processing chat message", e)
		}
	}
}
