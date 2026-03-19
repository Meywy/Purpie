package dev.meywy.purpie.utils

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.google.gson.JsonSyntaxException
import java.net.HttpURLConnection

/**
 * Extension functions for HTTP Response parsing with Result<T> type safety.
 *
 * Consolidates common patterns for:
 * - HTTP status code handling
 * - JSON body parsing
 * - Error handling with proper messages
 *
 * Supports java.net.HttpURLConnection (standard Java HTTP library).
 */

/**
 * Parse java.net.HttpURLConnection response as JSON using a custom parser.
 *
 * Handles status codes and JSON parsing with Result<T> type safety.
 *
 * @param parser Lambda that extracts desired data from JSON object
 * @return Result<T> - Success with parsed data or Failure with error message
 *
 * Usage:
 * ```
 * connection.parseJson { json ->
 *     json["name"]?.asString
 * }.onSuccess { name -> ... }
 *  .onFailure { error, _ -> ... }
 * ```
 */
inline fun <reified T> HttpURLConnection.parseJson(
    crossinline parser: (JsonObject) -> T?
): Result<T> {
    return when (responseCode) {
        200 -> {
            try {
                val response = inputStream.bufferedReader().readText()
                val jsonElement = JsonParser.parseString(response)
                if (!jsonElement.isJsonObject) {
                    return Result.Failure("Response is not a JSON object")
                }

                val jsonObject = jsonElement.asJsonObject
                val data = parser(jsonObject)
                    ?: return Result.Failure("Parser returned null - invalid data format")

                Result.Success(data)
            } catch (e: JsonSyntaxException) {
                Result.Failure("Invalid JSON response: ${e.message}", e)
            } catch (e: Exception) {
                Result.Failure("Error parsing response: ${e.message}", e)
            }
        }
        404 -> Result.Failure("Not found (HTTP 404)")
        else -> Result.Failure("HTTP error $responseCode: $responseMessage")
    }
}

/**
 * Parse java.net.HttpURLConnection response as JsonObject.
 *
 * Simpler version when no custom parsing logic is needed.
 *
 * @return Result<JsonObject> with parsed object or error
 */
fun HttpURLConnection.parseJsonObject(): Result<JsonObject> {
    return when (responseCode) {
        200 -> {
            try {
                val response = inputStream.bufferedReader().readText()
                val jsonElement = JsonParser.parseString(response)
                if (!jsonElement.isJsonObject) {
                    return Result.Failure("Response is not a JSON object")
                }
                Result.Success(jsonElement.asJsonObject)
            } catch (e: JsonSyntaxException) {
                Result.Failure("Invalid JSON: ${e.message}", e)
            } catch (e: Exception) {
                Result.Failure("Error: ${e.message}", e)
            }
        }
        404 -> Result.Failure("Not found (HTTP 404)")
        else -> Result.Failure("HTTP error $responseCode: $responseMessage")
    }
}
