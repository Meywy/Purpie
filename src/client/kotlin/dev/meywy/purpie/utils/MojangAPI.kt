package dev.meywy.purpie.utils

import com.google.gson.Gson
import com.google.gson.JsonObject
import org.slf4j.LoggerFactory
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

/**
 * Mojang API client for resolving player names to UUIDs and vice versa
 * Includes local caching for improved performance
 */
object MojangAPI {
	private val logger = LoggerFactory.getLogger("MojangAPI")
	private val gson = Gson()
	private val executor = Executors.newFixedThreadPool(2)
	
	// Local UUID cache (persistent for session)
	private val uuidCache = ConcurrentHashMap<String, String>()
	// Local name cache (UUID -> name)
	private val nameCache = ConcurrentHashMap<String, String>()
	
	/**
	 * Get UUID from player name using Mojang API with caching
	 * Makes async call to avoid blocking game thread
	 * 
	 * @param playerName The player's username
	 * @param onResponse Callback with UUID string or null on error/not found
	 */
	fun getUUIDFromName(playerName: String, onResponse: (String?) -> Unit) {
		// Check cache first
		uuidCache[playerName]?.let { cachedUUID ->
			logger.debug("UUID cache hit for: $playerName")
			onResponse(cachedUUID)
			return
		}
		
		// Async API call to avoid blocking
		executor.submit {
			try {
				val response = fetchUUIDFromMojangAPI(playerName)
				if (response != null) {
					// Cache the result
					uuidCache[playerName] = response
					logger.debug("Resolved UUID for $playerName: $response (cached)")
					onResponse(response)
				} else {
					logger.warn("Could not resolve UUID for player: $playerName")
					onResponse(null)
				}
			} catch (e: Exception) {
				logger.error("Error fetching UUID for player: $playerName", e)
				onResponse(null)
			}
		}
	}
	
	/**
	 * Get player name from UUID using Mojang API with caching
	 * Makes async call to avoid blocking game thread
	 * 
	 * @param uuid The player's UUID (with or without dashes)
	 * @param onResponse Callback with player name or null on error/not found
	 */
	fun getNameFromUUID(uuid: String, onResponse: (String?) -> Unit) {
		// Normalize UUID (remove dashes if present)
		val normalizedUUID = uuid.replace("-", "")
		
		// Check cache first
		nameCache[normalizedUUID]?.let { cachedName ->
			logger.debug("Name cache hit for UUID: $normalizedUUID")
			onResponse(cachedName)
			return
		}
		
		// Async API call to avoid blocking
		executor.submit {
			try {
				val response = fetchNameFromMojangAPI(normalizedUUID)
				if (response != null) {
					// Cache the result
					nameCache[normalizedUUID] = response
					logger.debug("Resolved name for UUID $normalizedUUID: $response (cached)")
					onResponse(response)
				} else {
					logger.warn("Could not resolve name for UUID: $normalizedUUID")
					onResponse(null)
				}
			} catch (e: Exception) {
				logger.error("Error fetching name for UUID: $normalizedUUID", e)
				onResponse(null)
			}
		}
	}
	
	/**
	 * Fetch UUID from Mojang API
	 * 
	 * @param playerName The player's username
	 * @return UUID without dashes, or null if not found
	 */
	private fun fetchUUIDFromMojangAPI(playerName: String): String? {
		val url = URL("https://api.mojang.com/users/profiles/minecraft/$playerName")
		
		val connection = url.openConnection() as HttpURLConnection
		connection.requestMethod = "GET"
		connection.connectTimeout = 5000
		connection.readTimeout = 5000
		
		return try {
			if (connection.responseCode == 200) {
				val response = connection.inputStream.bufferedReader().use { it.readText() }
				val json = gson.fromJson(response, JsonObject::class.java)
				
				// Extract UUID and remove dashes
				val uuid = json.get("id")?.asString
				if (uuid != null) {
					logger.debug("Mojang API returned UUID for $playerName")
					uuid
				} else {
					logger.warn("No UUID in Mojang API response for: $playerName")
					null
				}
			} else if (connection.responseCode == 404) {
				logger.warn("Player not found on Mojang API: $playerName")
				null
			} else {
				logger.warn("Mojang API error (code ${connection.responseCode}) for: $playerName")
				null
			}
		} finally {
			connection.disconnect()
		}
	}
	
	/**
	 * Fetch player name from Mojang API using UUID
	 * 
	 * @param uuid The player's UUID (without dashes)
	 * @return Player name or null if not found
	 */
	private fun fetchNameFromMojangAPI(uuid: String): String? {
		val url = URL("https://sessionserver.mojang.com/session/minecraft/profile/$uuid")
		
		val connection = url.openConnection() as HttpURLConnection
		connection.requestMethod = "GET"
		connection.connectTimeout = 5000
		connection.readTimeout = 5000
		
		return try {
			if (connection.responseCode == 200) {
				val response = connection.inputStream.bufferedReader().use { it.readText() }
				val json = gson.fromJson(response, JsonObject::class.java)
				
				// Extract name
				val name = json.get("name")?.asString
				if (name != null) {
					logger.debug("Mojang API returned name for UUID: $uuid")
					name
				} else {
					logger.warn("No name in Mojang API response for UUID: $uuid")
					null
				}
			} else if (connection.responseCode == 404) {
				logger.warn("UUID not found on Mojang API: $uuid")
				null
			} else {
				logger.warn("Mojang API error (code ${connection.responseCode}) for UUID: $uuid")
				null
			}
		} finally {
			connection.disconnect()
		}
	}
}
