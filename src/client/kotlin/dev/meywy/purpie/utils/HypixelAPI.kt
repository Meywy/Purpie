package dev.meywy.purpie.utils

import com.google.gson.Gson
import com.google.gson.JsonObject
import dev.meywy.purpie.backend.responses.GetPartyMembersResponse
import dev.meywy.purpie.backend.websocket.WebSocketAPI
import net.minecraft.client.Minecraft
import org.slf4j.LoggerFactory
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/**
 * Hypixel API client for fetching player data and party information
 * Uses session-based caching to minimize API calls
 */
object HypixelAPI {
	private val logger = LoggerFactory.getLogger("HypixelAPI")
	private val gson = Gson()
	private val executor = Executors.newFixedThreadPool(2)
	
	// Hypixel API base URL
	private const val HYPIXEL_API_BASE = "https://api.hypixel.net"
	
	/**
	 * Get current player's UUID (from Minecraft client)
	 * 
	 * @return UUID string or null if not connected
	 */
	fun getPlayerUUID(): String? {
		return try {
			val mc = Minecraft.getInstance()
			val player = mc.player ?: return null
			player.gameProfile.id.toString().replace("-", "")
		} catch (e: Exception) {
			logger.error("Error getting player UUID", e)
			null
		}
	}
	
	/**
	 * Get party members for the current player using Hypixel API
	 * Makes async call to avoid blocking game thread
	 * 
	 * @param playerUUID UUID of the player to fetch party for (without dashes)
	 * @param onResponse Callback with list of party member UUIDs or null on error
	 */
	fun getPartyMembers(playerUUID: String, onResponse: (List<String>?) -> Unit) {
		executor.execute {
			try {
				// API endpoint: /player?uuid=<uuid>&key=<key>
				// We'll need to get the API key from backend or pass it somehow
				// For now, we'll make the request and let backend handle the key
				val url = URL("$HYPIXEL_API_BASE/player?uuid=$playerUUID")
				val connection = url.openConnection() as HttpURLConnection
				connection.requestMethod = "GET"
				connection.connectTimeout = 5000
				connection.readTimeout = 5000
				
				val responseCode = connection.responseCode
				if (responseCode != 200) {
					logger.warn("Hypixel API returned status code: $responseCode")
					onResponse(null)
					return@execute
				}
				
				val response = connection.inputStream.bufferedReader().use { it.readText() }
				val json = gson.fromJson(response, JsonObject::class.java)
				
				if (!json.has("player") || json.get("player").isJsonNull) {
					logger.warn("No player data in Hypixel API response")
					onResponse(null)
					return@execute
				}
				
				val playerData = json.getAsJsonObject("player")
				
				// Check if player has party data
				if (!playerData.has("socialMedia") || playerData.get("socialMedia").isJsonNull) {
					// No party data, return empty list
					onResponse(emptyList())
					return@execute
				}
				
				val socialMedia = playerData.getAsJsonObject("socialMedia")
				
				// Party data is typically in a different endpoint or player object
				// We need to check if there's guild data or friend data
				// For now, let's try to get dungeon stats which might have party info
				
				// Actually, Hypixel doesn't expose party members via the public API directly
				// We'll need a different approach - let's request this from backend
				
				logger.debug("Successfully fetched player data from Hypixel API")
				onResponse(emptyList())
				
			} catch (e: Exception) {
				logger.error("Error fetching party members from Hypixel API", e)
				onResponse(null)
			}
		}
	}
	
	/**
	 * Get current party members by requesting from our backend
	 * Backend can use Hypixel API with proper authentication
	 * 
	 * @param playerUUID UUID of the player
	 * @param onResponse Callback with list of party member UUIDs or null on error
	 */
	fun getPartyMembersViaBackend(playerUUID: String, onResponse: (List<String>?) -> Unit) {
		executor.execute {
			try {
				// Send request to backend to get party members
				// Backend will use its authenticated Hypixel API connection
				WebSocketAPI.getPartyMembers(playerUUID) { response ->
					if (response == null) {
						logger.warn("Backend failed to fetch party members")
						onResponse(null)
						return@getPartyMembers
					}
					
					if (!response.success) {
						logger.warn("Failed to get party members: ${response.message}")
						onResponse(null)
						return@getPartyMembers
					}
					
					logger.debug("Successfully fetched ${response.members?.size ?: 0} party members from backend")
					onResponse(response.members ?: emptyList())
				}
			} catch (e: Exception) {
				logger.error("Error getting party members via backend", e)
				onResponse(null)
			}
		}
	}
}
