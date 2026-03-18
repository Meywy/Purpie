package dev.meywy.purpie.backend

/**
 * Backend API constants and configuration
 */
object BackendConstants {
    private const val BACKEND_URL = "http://localhost:3000"
    private const val WEBSOCKET_URL = "ws://localhost:3000/ws"
    private const val API_PREFIX = "$BACKEND_URL/api"
    
    // WebSocket configuration
    const val WS_URL = WEBSOCKET_URL
    const val WS_TIMEOUT_SECONDS = 30
    const val WS_RECONNECT_TIMEOUT_MS = 500
    const val WS_MAX_RECONNECT_TIMEOUT_MS = 30000
    const val WS_MAX_RECONNECT_ATTEMPTS = 10
    const val WS_MESSAGE_QUEUE_SIZE = 100
    
    // Auth endpoints (deprecated - kept for reference)
    const val AUTH_LOGIN_ENDPOINT = "$API_PREFIX/auth/login"
    
    // Shitter endpoints (deprecated - kept for reference)
    const val SHITTER_ADD_ENDPOINT = "$API_PREFIX/shitter/add"
    const val SHITTER_LIST_ENDPOINT = "$API_PREFIX/shitter/list"
    
    // HTTP configuration (timeout in seconds, deprecated)
    const val HTTP_TIMEOUT_SECONDS = 30
}

