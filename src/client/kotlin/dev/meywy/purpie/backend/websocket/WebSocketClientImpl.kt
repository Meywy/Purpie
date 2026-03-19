package dev.meywy.purpie.backend.websocket

import org.java_websocket.client.WebSocketClient
import org.java_websocket.handshake.ServerHandshake
import java.net.URI
import java.util.*
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit
import org.slf4j.LoggerFactory

/**
 * Singleton WebSocket client for communicating with the backend server.
 *
 * Features:
 * - Automatic reconnection with exponential backoff
 * - Message queueing while disconnected
 * - Request-response matching using requestIds
 * - Timeout handling for long-running requests
 * - Connection status tracking
 */
object PurpieWebSocketClient {

	private val logger = LoggerFactory.getLogger("PurpieWebSocket")

	private var client: InternalWebSocketClient? = null
	private var connectionStatus: ConnectionStatus = ConnectionStatus.DISCONNECTED
		set(value) {
			field = value
			onStatusChanged(value)
			statusChangeListeners.forEach { it(value) }
		}

	// Request tracking
	private val pendingRequests = ConcurrentHashMap<String, RequestCallback>()
	private val messageQueue = mutableListOf<QueuedMessage>()
	private val MAX_QUEUE_SIZE = 100

	// Reconnection settings
	private var reconnectAttempt = 0
	private val MAX_RECONNECT_ATTEMPTS = 10
	private var lastReconnectTime = 0L
	private val scheduler: ScheduledExecutorService = Executors.newScheduledThreadPool(1)

	// Event callbacks
	private var onConnected: (() -> Unit)? = null
	private var onDisconnected: (() -> Unit)? = null
	private var onStatusChanged: (ConnectionStatus) -> Unit = {}
	private var onError: (String) -> Unit = {}
	private val statusChangeListeners = mutableListOf<(ConnectionStatus) -> Unit>()

	/**
	 * Connect to the WebSocket server
	 */
	fun connect(url: String = "ws://localhost:3000/ws") {
		when {
			client != null && connectionStatus in listOf(ConnectionStatus.CONNECTING, ConnectionStatus.CONNECTED) -> {
				logger.warn("Already connecting or connected")
				return
			}
		}

		logger.info("Connecting to WebSocket: $url")
		connectionStatus = ConnectionStatus.CONNECTING
		reconnectAttempt = 0

		try {
			client = InternalWebSocketClient(URI(url))
			client!!.connect()
		} catch (e: Exception) {
			logger.error("Failed to connect to WebSocket", e)
			connectionStatus = ConnectionStatus.DISCONNECTED
			onError("Failed to connect: ${e.message}")
			scheduleReconnect()
		}
	}

	/**
	 * Disconnect from the server
	 */
	fun disconnect() {
		logger.info("Disconnecting from WebSocket")
		connectionStatus = ConnectionStatus.DISCONNECTED
		try {
			client?.close()
		} catch (e: Exception) {
			logger.error("Error closing WebSocket", e)
		}
		client = null
	}

	/**
	 * Check if currently connected
	 */
	fun isConnected(): Boolean = connectionStatus == ConnectionStatus.CONNECTED

	/**
	 * Get current connection status
	 */
	fun getConnectionStatus(): ConnectionStatus = connectionStatus

	/**
	 * Get number of pending requests
	 */
	fun getPendingRequestCount(): Int = pendingRequests.size

	/**
	 * Send a message and wait for response with callback
	 */
	fun sendMessage(
		type: MessageType,
		data: Any,
		callback: (WebSocketMessage) -> Unit = {}
	) {
		val requestId = generateRequestId()

		// Register callback before sending
		val callback_obj = RequestCallback(
			callback = callback,
			timestamp = System.currentTimeMillis(),
			timeout = 30_000L // 30 second timeout
		)
		pendingRequests[requestId] = callback_obj

		// Create and send message
		val message = WebSocketMessage.createRequest(type, requestId, data)

		when {
			isConnected() -> {
				try {
					client?.send(message.toJson())
					logger.debug("Sent message: ${type.id} (requestId: $requestId)")
				} catch (e: Exception) {
					logger.error("Error sending message", e)
					pendingRequests.remove(requestId)
					onError("Failed to send message: ${e.message}")
				}
			}
			messageQueue.size < MAX_QUEUE_SIZE -> {
				messageQueue.add(QueuedMessage(message, callback_obj))
				logger.debug("Queued message (${messageQueue.size}/${MAX_QUEUE_SIZE}): ${type.id}")
			}
			else -> {
				logger.error("Message queue full, discarding oldest message")
				messageQueue.removeAt(0)
				messageQueue.add(QueuedMessage(message, callback_obj))
				pendingRequests.remove(requestId)
				onError("Message queue full, message may be lost")
			}
		}
	}

	/**
	 * Handle incoming message from server
	 */
	private fun handleMessage(messageJson: String) {
		try {
			val message = WebSocketMessage.fromJson(messageJson)

			if (!message.isResponse()) {
				logger.debug("Received non-response message: ${message.type}")
				return
			}

			// Find and execute callback
			val callback = pendingRequests.remove(message.requestId)
			if (callback != null) {
				try {
					callback.callback(message)
					logger.debug("Executed callback for request: ${message.requestId}")
				} catch (e: Exception) {
					logger.error("Error executing callback", e)
				}
			} else {
				logger.warn("Received response for unknown request: ${message.requestId}")
			}
		} catch (e: Exception) {
			logger.error("Error parsing WebSocket message", e)
			onError("Failed to parse message: ${e.message}")
		}
	}

	/**
	 * Send all queued messages
	 */
	private fun flushMessageQueue() {
		if (messageQueue.isEmpty()) return

		logger.info("Flushing ${messageQueue.size} queued messages")
		val toSend = messageQueue.toList()
		messageQueue.clear()

		toSend.forEach { queued ->
			try {
				client?.send(queued.message.toJson())
				pendingRequests[queued.message.requestId] = queued.callback
				logger.debug("Sent queued message: ${queued.message.type}")
			} catch (e: Exception) {
				logger.error("Error sending queued message", e)
				onError("Failed to send queued message: ${e.message}")
			}
		}
	}

	/**
	 * Schedule a reconnection attempt with exponential backoff
	 */
	private fun scheduleReconnect() {
		if (reconnectAttempt >= MAX_RECONNECT_ATTEMPTS) {
			logger.error("Max reconnection attempts reached")
			connectionStatus = ConnectionStatus.DISCONNECTED
			onError("Failed to reconnect after $MAX_RECONNECT_ATTEMPTS attempts")
			return
		}

		reconnectAttempt++
		val backoffMs = minOf(500L * (1 shl (reconnectAttempt - 1)), 30_000L) // Exponential backoff, max 30s
		val delaySeconds = backoffMs / 1000

		logger.info("Scheduling reconnect attempt $reconnectAttempt/$MAX_RECONNECT_ATTEMPTS in ${delaySeconds}s")
		connectionStatus = ConnectionStatus.RECONNECTING

		scheduler.schedule({
			when (connectionStatus) {
				ConnectionStatus.RECONNECTING, ConnectionStatus.DISCONNECTED -> connect()
				else -> {} // Already connecting or connected
			}
		}, backoffMs, TimeUnit.MILLISECONDS)
	}

	/**
	 * Clean up expired pending requests (timeouts)
	 */
	private fun cleanupExpiredRequests() {
		val now = System.currentTimeMillis()
		val expired = pendingRequests.filter { (_, callback) ->
			now - callback.timestamp > callback.timeout
		}

		expired.forEach { (requestId, _) ->
			pendingRequests.remove(requestId)
			logger.warn("Request timed out: $requestId")
		}
	}

	/**
	 * Generate a unique request ID
	 */
	private fun generateRequestId(): String = UUID.randomUUID().toString()

	// ============ Event Callbacks ============

	fun onConnected(callback: () -> Unit) {
		this.onConnected = callback
	}

	fun onDisconnected(callback: () -> Unit) {
		this.onDisconnected = callback
	}

	fun onStatusChanged(callback: (ConnectionStatus) -> Unit) {
		statusChangeListeners.add(callback)
		// Call immediately with current status
		callback(connectionStatus)
	}

	fun onError(callback: (String) -> Unit) {
		this.onError = callback
	}

	// ============ Internal WebSocket Implementation ============

	private class InternalWebSocketClient(serverURI: URI) : WebSocketClient(serverURI) {

		override fun onOpen(handshakedata: ServerHandshake?) {
			logger.info("WebSocket connected")
			reconnectAttempt = 0
			connectionStatus = ConnectionStatus.CONNECTED
			onConnected?.invoke()
			flushMessageQueue()
			cleanupExpiredRequests()
		}

		override fun onMessage(message: String?) {
			if (message != null) {
				handleMessage(message)
			}
		}

		override fun onClose(code: Int, reason: String?, remote: Boolean) {
			logger.info("WebSocket closed: code=$code reason=$reason remote=$remote")
			connectionStatus = ConnectionStatus.DISCONNECTED
			onDisconnected?.invoke()
			scheduleReconnect()
		}

		override fun onError(ex: Exception?) {
			logger.error("WebSocket error", ex)
			onError?.invoke("WebSocket error: ${ex?.message}")
		}
	}

	/**
	 * Data class for storing pending request info
	 */
	private data class RequestCallback(
		val callback: (WebSocketMessage) -> Unit,
		val timestamp: Long,
		val timeout: Long
	)

	/**
	 * Data class for storing queued messages
	 */
	private data class QueuedMessage(
		val message: WebSocketMessage,
		val callback: RequestCallback
	)
}
