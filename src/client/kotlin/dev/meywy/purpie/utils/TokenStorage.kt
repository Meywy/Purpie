package dev.meywy.purpie.utils

import java.io.File

/**
 * Token and Player UUID storage
 * Stores authentication token and player UUID in local files
 * 
 * Files:
 * - ~/.purpie/token.txt - JWT authentication token
 * - ~/.purpie/playeruuid.txt - Player's Minecraft UUID
 */
object TokenStorage {
    private val tokenFile = File(System.getProperty("user.home"), ".purpie/token.txt")
    private val playerUUIDFile = File(System.getProperty("user.home"), ".purpie/playeruuid.txt")
    
    init {
        tokenFile.parentFile?.mkdirs()
    }
    
    /**
     * Save JWT authentication token
     */
    fun saveToken(token: String) {
        try {
            tokenFile.writeText(token)
        } catch (e: Exception) {
            println("❌ Failed to save token: ${e.message}")
        }
    }
    
    /**
     * Retrieve stored JWT token
     */
    fun getToken(): String? {
        return try {
            if (tokenFile.exists()) {
                tokenFile.readText().trim().ifEmpty { null }
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }
    
    /**
     * Clear JWT token (logout)
     */
    fun clearToken() {
        try {
            tokenFile.delete()
        } catch (e: Exception) {
            println("❌ Failed to clear token: ${e.message}")
        }
    }
    
    /**
     * Check if token exists
     */
    fun hasToken(): Boolean = getToken() != null
    
    /**
     * Save player's Minecraft UUID
     */
    fun savePlayerUUID(uuid: String) {
        try {
            playerUUIDFile.writeText(uuid)
        } catch (e: Exception) {
            println("❌ Failed to save player UUID: ${e.message}")
        }
    }
    
    /**
     * Retrieve stored player UUID
     */
    fun getPlayerUUID(): String? {
        return try {
            if (playerUUIDFile.exists()) {
                playerUUIDFile.readText().trim().ifEmpty { null }
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }
    
    /**
     * Clear player UUID (logout)
     */
    fun clearPlayerUUID() {
        try {
            playerUUIDFile.delete()
        } catch (e: Exception) {
            println("❌ Failed to clear player UUID: ${e.message}")
        }
    }
    
    /**
     * Clear all stored data (complete logout)
     */
    fun clearAll() {
        clearToken()
        clearPlayerUUID()
    }
}
