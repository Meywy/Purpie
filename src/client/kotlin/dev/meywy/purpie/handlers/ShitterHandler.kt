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
        
        // Guard clause: Check if token exists
        val token = TokenStorage.getToken() ?: run {
            ChatManager.error("Not authenticated! Please restart the game to auto-authenticate")
            return
        }
        
        ChatManager.info("Looking up player $target...")
        
        // Resolve player's UUID and username
        PlayerResolver.resolvePlayer(target) { uuid, username ->
            val validated = validatePlayerResolution(uuid, username, target) ?: return@resolvePlayer
            
            ChatManager.info("Adding ${validated.username} to shitter list...")
            
            WebSocketAPI.addShitter(token, validated.uuid, validated.username, reason) { response ->
                response?.let {
                    if (it.success) ChatManager.success(it.message ?: "Player added successfully")
                    else ChatManager.error(it.message ?: "Failed to add entry")
                } ?: ChatManager.error("No response from server")
            }
        }
    }
    
    /**
     * Handle remove command: /shitter remove <target>
     */
    fun removeShitter(target: String) {
        // Guard clause: Check if token exists
        val token = TokenStorage.getToken() ?: run {
            ChatManager.error("Not authenticated! Please restart the game to auto-authenticate")
            return
        }
        
        ChatManager.info("Looking up player $target...")
        
        // Resolve player's UUID and username
        PlayerResolver.resolvePlayer(target) { uuid, username ->
            val validated = validatePlayerResolution(uuid, username, target) ?: return@resolvePlayer
            
            ChatManager.info("Removing ${validated.username} from shitter list...")
            
            WebSocketAPI.removeShitter(token, validated.uuid) { response ->
                response?.let {
                    if (it.success) ChatManager.success(it.message ?: "Player removed successfully")
                    else ChatManager.error(it.message ?: "Failed to remove entry")
                } ?: ChatManager.error("No response from server")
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
        
        WebSocketAPI.getShitterList(page) { response ->
            response?.let { resp ->
                if (!resp.success || resp.data == null) {
                    ChatManager.error(resp.error ?: "Failed to fetch list")
                    return@let
                }
                
                val data = resp.data
                val entries = data.entries
                
                if (entries.isEmpty()) {
                    ChatManager.info("No entries found on page $page")
                    return@let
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
            } ?: ChatManager.error("No response from server")
        }
    }
    
    /**
     * Validate that player resolution succeeded and UUID is valid.
     * Returns ValidatedPlayer if all checks pass, null otherwise (error already displayed to user).
     */
    private fun validatePlayerResolution(uuid: String?, username: String?, target: String): ValidatedPlayer? {
        return when {
            uuid == null || username == null -> {
                ChatManager.error("Could not find player: $target")
                null
            }
            !InputValidator.isValidUUID(uuid) -> {
                ChatManager.error("Invalid UUID resolved from player lookup")
                null
            }
            else -> ValidatedPlayer(uuid, username)
        }
    }
    
    /**
     * Represents a player that has passed validation checks
     */
    private data class ValidatedPlayer(val uuid: String, val username: String)
}
