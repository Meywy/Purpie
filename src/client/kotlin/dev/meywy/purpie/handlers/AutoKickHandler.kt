package dev.meywy.purpie.handlers

import dev.meywy.purpie.module.ModuleManager
import dev.meywy.purpie.module.impl.dungeon.AutoKick
import net.minecraft.network.chat.Component
import org.slf4j.LoggerFactory

/**
 * Handler for chat message interception from ChatComponentMixin.
 * Dispatches messages to the AutoKick module for processing.
 */
object AutoKickHandler {
    private val logger = LoggerFactory.getLogger("AutoKickHandler")
    
    /**
     * Called from ChatComponentMixin when a chat message is received.
     * 
     * @param message The chat message component
     * @return true if the message should be cancelled (hidden), false otherwise
     */
    fun handleChatMessage(message: Component): Boolean {
        try {
            // Get the AutoKick module
            val autoKick = ModuleManager.getModule("AutoKick") as? AutoKick
            
            // If module doesn't exist or is disabled, don't process
            if (autoKick == null || !autoKick.enabled) {
                return false
            }
            
            // Extract text from component
            val text = message.string
            
            // Dispatch to AutoKick module
            return autoKick.onChatMessage(text, message)
            
        } catch (e: Exception) {
            logger.error("Error handling chat message in AutoKickHandler", e)
            return false
        }
    }
}
