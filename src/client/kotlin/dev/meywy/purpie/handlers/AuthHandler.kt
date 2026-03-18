package dev.meywy.purpie.handlers

import dev.meywy.purpie.backend.websocket.WebSocketAPI
import dev.meywy.purpie.utils.TokenStorage
import dev.meywy.purpie.utils.ChatManager
import org.slf4j.LoggerFactory

/**
 * Handles authentication using player UUID
 * Automatic login on game startup based on player's Minecraft UUID
 */
object AuthHandler {
    private val logger = LoggerFactory.getLogger("AuthHandler")
    
    /**
     * Automatic login based on player UUID
     * Called on game startup when player joins
     * No user interaction needed
     */
    fun autoLogin(playerUUID: String) {
        logger.info("Attempting auto-login with player UUID: $playerUUID")
        
        WebSocketAPI.login(playerUUID) { response ->
            if (response != null) {
                if (response.success && response.token != null) {
                    TokenStorage.savePlayerUUID(playerUUID)
                    TokenStorage.saveToken(response.token)
                    logger.info("Auto-authenticated successfully as $playerUUID")
                    ChatManager.success("✓ Connected to Purpie backend")
                } else {
                    // Login failed with explicit error
                    val errorMsg = response.error ?: "Unknown error"
                    logger.warn("Auto-login failed: $errorMsg")
                    ChatManager.error("✗ Failed to connect to backend: $errorMsg")
                }
            } else {
                // Response is null (parsing error or timeout)
                logger.warn("Auto-login failed: Response was null")
                ChatManager.error("✗ Failed to connect to backend: Connection error")
            }
        }
    }
    
    /**
     * Handle logout command: /purpie logout
     */
    fun logout() {
        logger.info("Logging out")
        WebSocketAPI.logout {
            TokenStorage.clearAll()
            ChatManager.success("Logged out successfully")
        }
    }
    
    /**
     * Handle status command: /purpie status
     */
    fun status() {
        val playerUUID = TokenStorage.getPlayerUUID()
        val hasToken = TokenStorage.hasToken()
        
        if (playerUUID != null && hasToken) {
            ChatManager.success("✓ Authenticated as $playerUUID")
        } else {
            ChatManager.error("✗ Not authenticated. Auto-login will be attempted on next game restart")
        }
    }
}
