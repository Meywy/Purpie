package dev.meywy.purpie.backend.websocket

import com.google.gson.Gson
import com.google.gson.JsonObject

/**
 * Enum defining all possible WebSocket message types.
 * Used to identify the purpose of each message in the protocol.
 */
enum class MessageType(val id: String) {
	// Client → Server requests
	LOGIN("LOGIN"),
	LOGOUT("LOGOUT"),
	ADD_SHITTER("ADD_SHITTER"),
	REMOVE_SHITTER("REMOVE_SHITTER"),
	CHECK_PLAYER("CHECK_PLAYER"),
	LIST_SHITTER("LIST_SHITTER"),
	GET_PARTY_MEMBERS("GET_PARTY_MEMBERS"),

	// Server → Client responses
	LOGIN_RESPONSE("LOGIN_RESPONSE"),
	LOGOUT_RESPONSE("LOGOUT_RESPONSE"),
	ADD_SHITTER_RESPONSE("ADD_SHITTER_RESPONSE"),
	REMOVE_SHITTER_RESPONSE("REMOVE_SHITTER_RESPONSE"),
	CHECK_PLAYER_RESPONSE("CHECK_PLAYER_RESPONSE"),
	LIST_SHITTER_RESPONSE("LIST_SHITTER_RESPONSE"),
	GET_PARTY_MEMBERS_RESPONSE("GET_PARTY_MEMBERS_RESPONSE"),

	// System messages
	CONNECT_STATUS("CONNECT_STATUS");

	companion object {
		fun fromId(id: String): MessageType? = values().find { it.id == id }
	}
}

/**
 * Enum representing the current connection status.
 */
enum class ConnectionStatus {
	CONNECTING,
	CONNECTED,
	DISCONNECTED,
	RECONNECTING;

	val isConnected: Boolean
		get() = this == CONNECTED
}

/**
 * Generic WebSocket message envelope.
 * All messages sent and received follow this structure.
 *
 * @param type The message type (LOGIN, LOGIN_RESPONSE, etc.)
 * @param requestId Unique identifier to match requests with responses
 * @param data The actual message payload (varies by type)
 * @param success Whether the operation was successful (for responses)
 * @param error Error message if operation failed (for responses)
 */
data class WebSocketMessage(
	val type: String,
	val requestId: String,
	val data: JsonObject? = null,
	val success: Boolean? = null,
	val error: String? = null
) {
	companion object {
		private val gson = Gson()

		/**
		 * Convert a JSON string to a WebSocketMessage
		 */
		fun fromJson(json: String): WebSocketMessage {
			return gson.fromJson(json, WebSocketMessage::class.java)
		}

		/**
		 * Create a request message (client → server)
		 */
		fun createRequest(type: MessageType, requestId: String, data: Any): WebSocketMessage {
			val jsonData = gson.toJsonTree(data).asJsonObject
			return WebSocketMessage(
				type = type.id,
				requestId = requestId,
				data = jsonData
			)
		}

		/**
		 * Create a response message (server → client)
		 */
		fun createResponse(
			type: MessageType,
			requestId: String,
			success: Boolean,
			data: Any? = null,
			error: String? = null
		): WebSocketMessage {
			val jsonData = if (data != null) gson.toJsonTree(data).asJsonObject else null
			return WebSocketMessage(
				type = type.id,
				requestId = requestId,
				data = jsonData,
				success = success,
				error = error
			)
		}
	}

	/**
	 * Convert this message to JSON string
	 */
	fun toJson(): String {
		val gson = Gson()
		return gson.toJson(this)
	}

	/**
	 * Check if this is a response message (ends with _RESPONSE)
	 */
	fun isResponse(): Boolean = type.endsWith("_RESPONSE")

	/**
	 * Get the MessageType enum value from the type string
	 */
	fun getMessageType(): MessageType? = MessageType.fromId(type)
}

/**
 * Request data for login operation (UUID-based)
 */
data class LoginRequest(
	val playerUUID: String
)

/**
 * Token response data from login operation
 */
data class TokenData(
	val token: String
)

/**
 * Request data for adding a player to shitter list
 */
data class AddShitterRequest(
	val token: String,
	val uuid: String,
	val username: String,
	val reason: String
)

/**
 * Request data for removing a player from shitter list
 */
data class RemoveShitterRequest(
	val token: String,
	val uuid: String
)

/**
 * Request data for checking if a player is on shitter list
 */
data class CheckPlayerRequest(
	val uuid: String
)

/**
 * Request data for getting shitter list
 */
data class ListShitterRequest(
	val page: Int = 1
)

/**
 * Request data for getting party members
 */
data class GetPartyMembersRequest(
	val playerUUID: String
)
