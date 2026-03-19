package dev.meywy.purpie.backend.websocket

import com.google.gson.Gson
import com.google.gson.JsonSyntaxException
import dev.meywy.purpie.utils.Result
import org.slf4j.Logger

/**
 * Utility object for parsing WebSocket message responses into typed data.
 *
 * This consolidates the common pattern of:
 * 1. Checking if response is successful
 * 2. Extracting and parsing JSON data
 * 3. Handling errors with fallbacks
 *
 * Used to eliminate duplicate parsing code across all WebSocket API methods.
 */
object ResponseParser {
    @PublishedApi
    internal val gson = Gson()

    /**
     * Parse a WebSocket message response to a typed Result.
     *
     * Handles:
     * - Null response checking
     * - Success status validation
     * - JSON parsing with error handling
     * - Missing data detection
     *
     * @param T The target type to parse the data into
     * @param response The WebSocket message response (can be null)
     * @param logger Logger for error reporting
     * @return Result<T> - Success with parsed data or Failure with error message
     */
    inline fun <reified T> parse(
        response: WebSocketMessage?,
        logger: Logger
    ): Result<T> {
        // Check for null response
        if (response == null) {
            return Result.Failure("No response received from server")
        }

        // Check success flag
        if (response.success != true) {
            val errorMsg = response.error ?: "Unknown error"
            return Result.Failure(errorMsg)
        }

        // Check for data
        val data = response.data
        if (data == null) {
            return Result.Failure("Response contains no data")
        }

        // Try to parse the data
        return try {
            val parsed = gson.fromJson(data.toString(), T::class.java)
            Result.Success(parsed)
        } catch (e: JsonSyntaxException) {
            logger.warn("Failed to parse response data: ${e.message}")
            Result.Failure("Failed to parse response: ${e.message}", e)
        } catch (e: Exception) {
            logger.error("Unexpected error parsing response", e)
            Result.Failure("Unexpected error: ${e.message}", e)
        }
    }

    /**
     * Parse a WebSocket response and handle both success and failure cases with callbacks.
     *
     * This is the primary method used in WebSocket API handlers.
     * It combines parsing with callback invocation in a clean, chainable way.
     *
     * @param T The target type to parse the data into
     * @param response The WebSocket message response (can be null)
     * @param logger Logger for error reporting
     * @param onSuccess Callback invoked on successful parse with the typed data
     * @param onError Callback invoked on parse failure with error message
     *
     * Usage:
     * ```
     * ResponseParser.parseAndHandle<AddShitterData>(
     *     response = response,
     *     logger = logger,
     *     onSuccess = { data ->
     *         onResponse(AddShitterResponse(success = true, data = data))
     *     },
     *     onError = { error ->
     *         onResponse(AddShitterResponse(success = false, message = error))
     *     }
     * )
     * ```
     */
    inline fun <reified T> parseAndHandle(
        response: WebSocketMessage?,
        logger: Logger,
        onSuccess: (T) -> Unit,
        onError: (String) -> Unit
    ) {
        parse<T>(response, logger)
            .onSuccess { data -> onSuccess(data) }
            .onFailure { error, _ -> onError(error) }
    }

    /**
     * Parse response and return data or null if parsing fails.
     * Used when a nullable result is acceptable.
     *
     * @param T The target type to parse the data into
     * @param response The WebSocket message response
     * @param logger Logger for error reporting
     * @return The parsed data or null on failure
     */
    inline fun <reified T> parseOrNull(
        response: WebSocketMessage?,
        logger: Logger
    ): T? {
        return parse<T>(response, logger).getOrNull()
    }
}
