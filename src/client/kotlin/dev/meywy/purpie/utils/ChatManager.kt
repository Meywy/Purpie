package dev.meywy.purpie.utils

import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import org.slf4j.LoggerFactory

/**
 * Utility for sending chat messages to the player in-game
 * Thread-safe: queues messages to be displayed on the main game thread
 */
object ChatManager {
    private val logger = LoggerFactory.getLogger("Purpie-Chat")
    
    /**
     * Schedule a message to be sent on the main game thread
     */
    private fun scheduleMessage(message: String) {
        try {
            Minecraft.getInstance().execute {
                val player = Minecraft.getInstance().player
                if (player != null) {
                    player.displayClientMessage(Component.literal(message), false)
                }
            }
        } catch (e: Exception) {
            logger.error("Failed to schedule chat message: ${e.message}")
        }
    }
    
    /**
     * Send an info message to chat
     */
    fun info(message: String) {
        scheduleMessage("§5[Purpie] §f$message")
        logger.info("[Purpie] $message")
    }
    
    /**
     * Send a success message to chat (green)
     */
    fun success(message: String) {
        scheduleMessage("§a✓ $message")
        logger.info("✓ $message")
    }
    
    /**
     * Send an error message to chat (red)
     */
    fun error(message: String) {
        scheduleMessage("§c❌ $message")
        logger.error("❌ $message")
    }
    
    /**
     * Send a warning message to chat (yellow)
     */
    fun warn(message: String) {
        scheduleMessage("§e⚠ $message")
        logger.warn("⚠ $message")
    }
    
    /**
     * Send a raw message to chat (no prefix or formatting)
     */
    fun raw(message: String) {
        scheduleMessage(message)
        logger.info(message)
    }
}


