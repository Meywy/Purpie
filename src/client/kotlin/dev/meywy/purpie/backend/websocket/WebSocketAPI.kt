package dev.meywy.purpie.backend.websocket

import com.google.gson.Gson
import dev.meywy.purpie.backend.responses.LoginResponse
import dev.meywy.purpie.backend.responses.AddShitterResponse
import dev.meywy.purpie.backend.responses.AddShitterData
import dev.meywy.purpie.backend.responses.RemoveShitterResponse
import dev.meywy.purpie.backend.responses.RemoveShitterData
import dev.meywy.purpie.backend.responses.CheckPlayerResponse
import dev.meywy.purpie.backend.responses.ListShitterResponse
import dev.meywy.purpie.backend.responses.ListShitterData
import dev.meywy.purpie.backend.responses.GetPartyMembersResponse
import org.slf4j.LoggerFactory

/**
 * High-level API for WebSocket communication with the backend.
 * Wraps PurpieWebSocketClient and handles request/response conversion.
 */
object WebSocketAPI {

	private val logger = LoggerFactory.getLogger("WebSocketAPI")
	private val gson = Gson()

	/**
	 * Send a login request to the server using player UUID
	 *
	 * @param playerUUID The player's Minecraft UUID
	 * @param onResponse Callback with the response or null on error
	 */
	fun login(
		playerUUID: String,
		onResponse: (LoginResponse?) -> Unit
	) {
		logger.info("Sending login request for player: $playerUUID")

		val request = LoginRequest(playerUUID)

		PurpieWebSocketClient.sendMessage(MessageType.LOGIN, request) { response ->
			try {
				if (response.success == true && response.data != null) {
					val tokenData = gson.fromJson(response.data.toString(), TokenData::class.java)
					onResponse(LoginResponse(success = true, token = tokenData.token))
					logger.info("Login successful for player: $playerUUID")
				} else {
					val error = response.error ?: "Unknown error"
					logger.warn("Login failed: $error")
					onResponse(LoginResponse(success = false, error = error))
				}
			} catch (e: Exception) {
				logger.error("Error parsing login response", e)
				onResponse(LoginResponse(success = false, error = "Failed to parse response"))
			}
		}
	}

	/**
	 * Send a logout request to the server
	 *
	 * @param onResponse Callback with success status
	 */
	fun logout(
		onResponse: (Boolean) -> Unit = {}
	) {
		logger.info("Sending logout request")

		PurpieWebSocketClient.sendMessage(MessageType.LOGOUT, mapOf<String, String>()) { response ->
			try {
				val success = response.success == true
				onResponse(success)
				if (success) {
					logger.info("Logout successful")
				} else {
					logger.warn("Logout failed: ${response.error}")
				}
			} catch (e: Exception) {
				logger.error("Error parsing logout response", e)
				onResponse(false)
			}
		}
	}

	/**
	 * Add a player to the shitter list
	 *
	 * @param token The JWT authentication token
	 * @param uuid The player's UUID
	 * @param username The player's username
	 * @param reason The reason for adding to list
	 * @param onResponse Callback with the response or null on error
	 */
	fun addShitter(
		token: String,
		uuid: String,
		username: String,
		reason: String,
		onResponse: (AddShitterResponse?) -> Unit
	) {
		logger.info("Sending add shitter request for: $username")

		val request = AddShitterRequest(token, uuid, username, reason)

		PurpieWebSocketClient.sendMessage(MessageType.ADD_SHITTER, request) { response ->
			try {
				if (response.success == true) {
					// Parse the data as AddShitterData
					val addData = if (response.data != null) {
						gson.fromJson(response.data.toString(), AddShitterData::class.java)
					} else {
						null
					}
					onResponse(AddShitterResponse(success = true, message = "Added $username to the shitter list", data = addData))
					logger.info("Added player to shitter list: $username")
				} else {
					val error = response.error ?: "Unknown error"
					logger.warn("Add shitter failed: $error")
					onResponse(AddShitterResponse(success = false, message = error))
				}
			} catch (e: Exception) {
				logger.error("Error parsing add shitter response", e)
				onResponse(AddShitterResponse(success = false, message = "Failed to parse response"))
			}
		}
	}

	/**
	 * Remove a player from the shitter list
	 *
	 * @param token The JWT authentication token
	 * @param uuid The player's UUID
	 * @param onResponse Callback with the response or null on error
	 */
	fun removeShitter(
		token: String,
		uuid: String,
		onResponse: (RemoveShitterResponse?) -> Unit
	) {
		logger.info("Sending remove shitter request for UUID: $uuid")

		val request = RemoveShitterRequest(token, uuid)

		PurpieWebSocketClient.sendMessage(MessageType.REMOVE_SHITTER, request) { response ->
			try {
				if (response.success == true) {
					// Parse the data as RemoveShitterData
					val removeData = if (response.data != null) {
						gson.fromJson(response.data.toString(), RemoveShitterData::class.java)
					} else {
						null
					}
					onResponse(RemoveShitterResponse(success = true, message = "Removed from the shitter list", data = removeData))
					logger.info("Removed player from shitter list: $uuid")
				} else {
					val error = response.error ?: "Unknown error"
					logger.warn("Remove shitter failed: $error")
					onResponse(RemoveShitterResponse(success = false, message = error))
				}
			} catch (e: Exception) {
				logger.error("Error parsing remove shitter response", e)
				onResponse(RemoveShitterResponse(success = false, message = "Failed to parse response"))
			}
		}
	}

	/**
	 * Check if a player is on the shitter list
	 *
	 * @param uuid The player's UUID
	 * @param onResponse Callback with the response or null on error
	 */
	fun checkPlayerOnShitterList(
		uuid: String,
		onResponse: (CheckPlayerResponse?) -> Unit
	) {
		logger.info("Checking if player is on shitter list: $uuid")

		val request = CheckPlayerRequest(uuid)

		PurpieWebSocketClient.sendMessage(MessageType.CHECK_PLAYER, request) { response ->
			try {
				if (response.success == true) {
					val isOnList = (response.data as? Map<*, *>)?.get("isOnList") as? Boolean ?: false
					val username = (response.data as? Map<*, *>)?.get("username") as? String
					val reason = (response.data as? Map<*, *>)?.get("reason") as? String
					val addedBy = (response.data as? Map<*, *>)?.get("addedBy") as? String
					
					onResponse(CheckPlayerResponse(
						success = true,
						isOnList = isOnList,
						username = username,
						reason = reason,
						addedBy = addedBy
					))
					logger.debug("Player check complete for: $uuid, onList: $isOnList")
				} else {
					val error = response.error ?: "Unknown error"
					logger.warn("Check player failed: $error")
					onResponse(CheckPlayerResponse(success = false, isOnList = false, error = error))
				}
			} catch (e: Exception) {
				logger.error("Error parsing check player response", e)
				onResponse(CheckPlayerResponse(success = false, isOnList = false, error = "Failed to parse response"))
			}
		}
	}

	/**
	 * Get the paginated shitter list from the server
	 *
	 * @param page The page number to fetch (1-indexed)
	 * @param onResponse Callback with the response or null on error
	 */
	fun getShitterList(
		page: Int = 1,
		onResponse: (ListShitterResponse?) -> Unit
	) {
		logger.info("Fetching shitter list (page: $page)")

		val request = ListShitterRequest(page)

		PurpieWebSocketClient.sendMessage(MessageType.LIST_SHITTER, request) { response ->
			try {
				if (response.success == true && response.data != null) {
					val listData = gson.fromJson(response.data.toString(), ListShitterData::class.java)
					val listResponse = ListShitterResponse(success = true, data = listData)
					onResponse(listResponse)
					logger.info("Fetched shitter list (page: $page, total: ${listResponse.data?.totalCount})")
				} else {
					val error = response.error ?: "Unknown error"
					logger.warn("List shitter failed: $error")
					onResponse(ListShitterResponse(success = false, error = error))
				}
			} catch (e: Exception) {
				logger.error("Error parsing list shitter response", e)
				onResponse(ListShitterResponse(success = false, error = "Failed to parse response"))
			}
		}
	}

	/**
	 * Check if the WebSocket is currently connected
	 */
	fun isConnected(): Boolean = PurpieWebSocketClient.isConnected()

	/**
	 * Get the current connection status
	 */
	fun getConnectionStatus(): ConnectionStatus = PurpieWebSocketClient.getConnectionStatus()

	/**
	 * Get the number of pending requests
	 */
	fun getPendingRequestCount(): Int = PurpieWebSocketClient.getPendingRequestCount()

	/**
	 * Get current party members using Hypixel API via backend
	 *
	 * @param playerUUID The player's UUID
	 * @param onResponse Callback with the response or null on error
	 */
	fun getPartyMembers(
		playerUUID: String,
		onResponse: (GetPartyMembersResponse?) -> Unit
	) {
		logger.info("Requesting party members for player: $playerUUID")

		val request = GetPartyMembersRequest(playerUUID)

		PurpieWebSocketClient.sendMessage(MessageType.GET_PARTY_MEMBERS, request) { response ->
			try {
				if (response.success == true && response.data != null) {
					val partyData = gson.fromJson(response.data.toString(), GetPartyMembersResponse::class.java)
					onResponse(partyData)
					logger.info("Successfully fetched ${partyData.members?.size ?: 0} party members")
				} else {
					val error = response.error ?: "Unknown error"
					logger.warn("Get party members failed: $error")
					onResponse(GetPartyMembersResponse(success = false, error = error))
				}
			} catch (e: Exception) {
				logger.error("Error parsing get party members response", e)
				onResponse(GetPartyMembersResponse(success = false, error = "Failed to parse response"))
			}
		}
	}
}
