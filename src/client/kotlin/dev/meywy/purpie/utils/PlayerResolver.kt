package dev.meywy.purpie.utils

import org.slf4j.LoggerFactory
import java.net.HttpURLConnection
import java.net.URL

/**
 * Resolves Minecraft player UUIDs and usernames via Mojang API
 */
object PlayerResolver {
    private val logger = LoggerFactory.getLogger("PlayerResolver")
    private const val MOJANG_UUID_ENDPOINT = "https://api.mojang.com/users/profiles/minecraft"
    private const val MOJANG_PROFILE_ENDPOINT = "https://sessionserver.mojang.com/session/minecraft/profile"
    
    /**
     * Resolve a player's UUID and current username
     * Can accept either a UUID or username
     */
    fun resolvePlayer(input: String, callback: (uuid: String?, username: String?) -> Unit) {
        Thread {
            try {
                if (InputValidator.looksLikeUUID(input)) {
                    resolveUsernameFromUUID(input, callback)
                } else {
                    resolveUUIDFromUsername(input, callback)
                }
            } catch (e: Exception) {
                logger.error("Player resolution failed: ${e.message}")
                callback(null, null)
            }
        }.start()
    }
    
    /**
     * Resolve UUID to username
     */
    private fun resolveUsernameFromUUID(uuid: String, callback: (uuid: String?, username: String?) -> Unit) {
        try {
            val url = URL("$MOJANG_PROFILE_ENDPOINT/$uuid")
            val connection = url.openConnection() as HttpURLConnection
            connection.connectTimeout = 5000
            connection.readTimeout = 5000
            connection.requestMethod = "GET"
            
            connection.parseJson<String> { json ->
                json.get("name")?.asString
            }.fold(
                onSuccess = { username ->
                    if (InputValidator.isValidUsername(username)) {
                        callback(uuid, username)
                    } else {
                        logger.warn("Invalid username resolved from UUID: $username")
                        callback(null, null)
                    }
                },
                onFailure = { error, _ ->
                    logger.warn("Failed to resolve UUID: $error")
                    callback(null, null)
                }
            )
        } catch (e: Exception) {
            logger.error("UUID to username resolution failed: ${e.message}")
            callback(null, null)
        }
    }
    
    /**
     * Resolve username to UUID
     */
    private fun resolveUUIDFromUsername(username: String, callback: (uuid: String?, username: String?) -> Unit) {
        try {
            if (!InputValidator.isValidUsername(username)) {
                logger.warn("Invalid username format: $username")
                callback(null, null)
                return
            }
            
            val url = URL("$MOJANG_UUID_ENDPOINT/$username")
            val connection = url.openConnection() as HttpURLConnection
            connection.connectTimeout = 5000
            connection.readTimeout = 5000
            connection.requestMethod = "GET"
            
            connection.parseJson<Pair<String, String>> { json ->
                val uuidWithoutHyphens = json.get("id")?.asString ?: return@parseJson null
                val resolvedUsername = json.get("name")?.asString ?: return@parseJson null
                
                // Format UUID with hyphens: xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx
                val formattedUUID = "${uuidWithoutHyphens.substring(0, 8)}-" +
                    "${uuidWithoutHyphens.substring(8, 12)}-" +
                    "${uuidWithoutHyphens.substring(12, 16)}-" +
                    "${uuidWithoutHyphens.substring(16, 20)}-" +
                    "${uuidWithoutHyphens.substring(20, 32)}"
                
                if (InputValidator.isValidUUID(formattedUUID)) {
                    Pair(formattedUUID, resolvedUsername)
                } else {
                    logger.warn("Invalid UUID resolved: $formattedUUID")
                    null
                }
            }.fold(
                onSuccess = { (uuid, resolvedUsername) ->
                    callback(uuid, resolvedUsername)
                },
                onFailure = { error, _ ->
                    if (error.contains("404")) {
                        logger.warn("Player not found: $username")
                    } else {
                        logger.warn("Failed to resolve username: $error")
                    }
                    callback(null, null)
                }
            )
        } catch (e: Exception) {
            logger.error("Username to UUID resolution failed: ${e.message}")
            callback(null, null)
        }
    }
}
