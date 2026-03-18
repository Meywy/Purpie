package dev.meywy.purpie.backend.websocket

import org.slf4j.LoggerFactory

/**
 * Handles responses from the WebSocket server and routes them to appropriate callbacks.
 * This is an internal class used by PurpieWebSocketClient.
 */
object ResponseHandler {

	private val logger = LoggerFactory.getLogger("ResponseHandler")
	private val callbackRegistry = mutableMapOf<String, (WebSocketMessage) -> Unit>()

	/**
	 * Register a callback for a specific request ID
	 */
	fun registerCallback(requestId: String, callback: (WebSocketMessage) -> Unit) {
		callbackRegistry[requestId] = callback
		logger.debug("Registered callback for request: $requestId")
	}

	/**
	 * Handle an incoming response message
	 */
	fun handleResponse(response: WebSocketMessage) {
		val callback = callbackRegistry.remove(response.requestId)

		if (callback != null) {
			try {
				callback(response)
				logger.debug("Executed callback for response: ${response.requestId}")
			} catch (e: Exception) {
				logger.error("Error executing response callback", e)
			}
		} else {
			logger.warn("No callback registered for response: ${response.requestId}")
		}
	}

	/**
	 * Remove a callback without executing it (e.g., on timeout)
	 */
	fun removeCallback(requestId: String) {
		callbackRegistry.remove(requestId)
		logger.debug("Removed callback for request: $requestId")
	}

	/**
	 * Get all pending request IDs
	 */
	fun getAllPendingRequests(): List<String> = callbackRegistry.keys.toList()

	/**
	 * Clear all registered callbacks
	 */
	fun clearAll() {
		callbackRegistry.clear()
		logger.debug("Cleared all callbacks")
	}

	/**
	 * Get number of pending callbacks
	 */
	fun getPendingCount(): Int = callbackRegistry.size
}
