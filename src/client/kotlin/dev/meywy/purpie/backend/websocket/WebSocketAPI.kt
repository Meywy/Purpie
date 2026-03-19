package dev.meywy.purpie.backend.websocket

import dev.meywy.purpie.backend.responses.LoginResponse
import dev.meywy.purpie.backend.responses.AddShitterResponse
import dev.meywy.purpie.backend.responses.AddShitterData
import dev.meywy.purpie.backend.responses.RemoveShitterResponse
import dev.meywy.purpie.backend.responses.RemoveShitterData
import dev.meywy.purpie.backend.responses.CheckPlayerResponse
import dev.meywy.purpie.backend.responses.ListShitterResponse
import dev.meywy.purpie.backend.responses.ListShitterData
import org.slf4j.LoggerFactory

/**
 * High-level API for WebSocket communication with the backend.
 * Wraps PurpieWebSocketClient and handles request/response conversion.
 */
object WebSocketAPI {

	private val logger = LoggerFactory.getLogger("WebSocketAPI")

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
			ResponseParser.parseAndHandle<TokenData>(
				response = response,
				logger = logger,
				onSuccess = { tokenData ->
					onResponse(LoginResponse(success = true, token = tokenData.token))
					logger.info("Login successful for player: $playerUUID")
				},
				onError = { error ->
					logger.warn("Login failed: $error")
					onResponse(LoginResponse(success = false, error = error))
				}
			)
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
			ResponseParser.parse<Unit>(response, logger)
				.onSuccess {
					onResponse(true)
					logger.info("Logout successful")
				}
				.onFailure { error, _ ->
					logger.warn("Logout failed: $error")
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
			ResponseParser.parseAndHandle<AddShitterData>(
				response = response,
				logger = logger,
				onSuccess = { addData ->
					onResponse(AddShitterResponse(success = true, message = "Added $username to the shitter list", data = addData))
					logger.info("Added player to shitter list: $username")
				},
				onError = { error ->
					logger.warn("Add shitter failed: $error")
					onResponse(AddShitterResponse(success = false, message = error))
				}
			)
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
			ResponseParser.parseAndHandle<RemoveShitterData>(
				response = response,
				logger = logger,
				onSuccess = { removeData ->
					onResponse(RemoveShitterResponse(success = true, message = "Removed from the shitter list", data = removeData))
					logger.info("Removed player from shitter list: $uuid")
				},
				onError = { error ->
					logger.warn("Remove shitter failed: $error")
					onResponse(RemoveShitterResponse(success = false, message = error))
				}
			)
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
			ResponseParser.parse<Map<String, Any>>(response, logger)
				.onSuccess { data ->
					val isOnList = (data as? Map<*, *>)?.get("isOnList") as? Boolean ?: false
					val username = (data as? Map<*, *>)?.get("username") as? String
					val reason = (data as? Map<*, *>)?.get("reason") as? String
					val addedBy = (data as? Map<*, *>)?.get("addedBy") as? String
					
					onResponse(CheckPlayerResponse(
						success = true,
						isOnList = isOnList,
						username = username,
						reason = reason,
						addedBy = addedBy
					))
					logger.debug("Player check complete for: $uuid, onList: $isOnList")
				}
				.onFailure { error, _ ->
					logger.warn("Check player failed: $error")
					onResponse(CheckPlayerResponse(success = false, isOnList = false, error = error))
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
			ResponseParser.parseAndHandle<ListShitterData>(
				response = response,
				logger = logger,
				onSuccess = { listData ->
					val listResponse = ListShitterResponse(success = true, data = listData)
					onResponse(listResponse)
					logger.info("Fetched shitter list (page: $page, total: ${listResponse.data?.totalCount})")
				},
				onError = { error ->
					logger.warn("List shitter failed: $error")
					onResponse(ListShitterResponse(success = false, error = error))
				}
			)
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
}
