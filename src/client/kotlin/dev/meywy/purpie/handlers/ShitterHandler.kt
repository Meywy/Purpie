package dev.meywy.purpie.handlers

import dev.meywy.purpie.backend.websocket.WebSocketAPI
import dev.meywy.purpie.utils.InputValidator
import dev.meywy.purpie.utils.PlayerResolver
import dev.meywy.purpie.utils.TokenStorage
import dev.meywy.purpie.utils.ChatManager
import org.slf4j.LoggerFactory

/**
 * Handles shitter list commands (add, list)
 * Requires UUID-based authentication
 */
object ShitterHandler {
    private val logger = LoggerFactory.getLogger("ShitterHandler")
    
    /**
     * Handle add command: /shitter add <target> <reason>
     */
    fun addShitter(target: String, reason: String) {
        // Validate reason format
        if (!InputValidator.isValidReason(reason)) {
            ChatManager.error(InputValidator.getReasonErrorMessage(reason))
            return
        }
        
        // Check if token exists
        val token = TokenStorage.getToken()
        if (token == null) {
            ChatManager.error("Not authenticated! Please restart the game to auto-authenticate")
            return
        }
        
        ChatManager.info("Looking up player $target...")
        
        // Resolve player's UUID and username
        PlayerResolver.resolvePlayer(target) { uuid, username ->
            if (uuid == null || username == null) {
                ChatManager.error("Could not find player: $target")
                return@resolvePlayer
            }
            
            // Validate resolved UUID
            if (!InputValidator.isValidUUID(uuid)) {
                ChatManager.error("Invalid UUID resolved from player lookup")
                return@resolvePlayer
            }
            
            ChatManager.info("Adding $username to shitter list...")
            
            // Call backend to add entry (token is obtained automatically from backend)
            WebSocketAPI.addShitter(token, uuid, username, reason) { response ->
                if (response != null && response.success) {
                    ChatManager.success("${response.message}")
                } else {
                    val errorMsg = response?.message ?: "Failed to add entry"
                    ChatManager.error(errorMsg)
                }
            }
        }
    }
    
    /**
     * Handle remove command: /shitter remove <target>
     */
    fun removeShitter(target: String) {
        // Check if token exists
        val token = TokenStorage.getToken()
        if (token == null) {
            ChatManager.error("Not authenticated! Please restart the game to auto-authenticate")
            return
        }
        
        ChatManager.info("Looking up player $target...")
        
        // Resolve player's UUID and username
        PlayerResolver.resolvePlayer(target) { uuid, username ->
            if (uuid == null || username == null) {
                ChatManager.error("Could not find player: $target")
                return@resolvePlayer
            }
            
            // Validate resolved UUID
            if (!InputValidator.isValidUUID(uuid)) {
                ChatManager.error("Invalid UUID resolved from player lookup")
                return@resolvePlayer
            }
            
            ChatManager.info("Removing $username from shitter list...")
            
            // Call backend to remove entry
            WebSocketAPI.removeShitter(token, uuid) { response ->
                if (response != null && response.success) {
                    ChatManager.success("${response.message}")
                } else {
                    val errorMsg = response?.message ?: "Failed to remove entry"
                    ChatManager.error(errorMsg)
                }
            }
        }
    }
    
    /**
     * Handle list command: /shitter list [page]
     */
    fun listShitter(page: Int = 1) {
        // Validate page number
        if (!InputValidator.isValidPageNumber(page)) {
            ChatManager.error("Page must be greater than 0")
            return
        }
        
        ChatManager.info("Fetching shitter list (page $page)...")
        
        // Call backend to fetch list (no authentication needed for list)
        WebSocketAPI.getShitterList(page) { response ->
            if (response != null && response.success && response.data != null) {
                val data = response.data!!
                val entries = data.entries
                
                if (entries.isEmpty()) {
                    ChatManager.info("No entries found on page $page")
                    return@getShitterList
                }
                
                ChatManager.raw("§5━".repeat(60))
                ChatManager.raw("§d📋 Shitter List (Page ${data.currentPage}/${data.totalPages}, Total: ${data.totalCount})")
                ChatManager.raw("§5━".repeat(60))
                
                entries.forEachIndexed { index, entry ->
                    ChatManager.raw("§f${index + 1}. §b${entry.username} §7[${entry.uuid.take(8)}...] §8- §f${entry.reason}")
                    ChatManager.raw("§7  Added by: §f${entry.addedBy} §7at §f${entry.createdAt}")
                }
                
                ChatManager.raw("§5━".repeat(60))
                
                // Show navigation info if applicable
                if (data.totalPages > 1) {
                    ChatManager.info("Use /shitter list ${data.currentPage + 1} to see next page")
                }
            } else {
                ChatManager.error("Failed to fetch list: ${response?.error ?: "Unknown error"}")
            }
        }
    }
}
