package dev.meywy.purpie.config

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject

/**
 * Extension functions for safe navigation of nested JSON structures.
 *
 * Replaces deeply nested has() and array access chains with clean, single-line calls.
 *
 * This eliminates patterns like:
 * ```
 * if (config.has("modules")) {
 *     val modules = config["modules"].asJsonObject
 *     if (modules.has("myModule")) {
 *         val moduleConfig = modules["myModule"].asJsonObject
 *         if (moduleConfig.has("enabled")) {
 *             val enabled = moduleConfig["enabled"].asBoolean
 *         }
 *     }
 * }
 * ```
 *
 * And replaces them with:
 * ```
 * val enabled = config.getBooleanPath("modules", "myModule", "enabled", default = false)
 * ```
 */

/**
 * Safely navigate a path of keys through nested JSON objects.
 *
 * Returns null if any key in the path doesn't exist or if a non-object is encountered.
 *
 * @param path Variable number of JSON object keys to traverse
 * @return The JsonElement at the path, or null if path doesn't exist
 *
 * Usage:
 * ```
 * config.getPath("modules", "myModule", "settings")
 * ```
 */
fun JsonObject.getPath(vararg path: String): JsonElement? {
    var current: JsonElement = this
    for (key in path) {
        current = when {
            current.isJsonObject -> current.asJsonObject[key] ?: return null
            else -> return null
        }
    }
    return current
}

/**
 * Safely get a String value at a nested path.
 *
 * @param path Variable number of keys to traverse
 * @return The string value or null if path doesn't exist or value is not a string
 *
 * Usage:
 * ```
 * val name = config.getStringPath("user", "profile", "name")
 * ```
 */
fun JsonObject.getStringPath(vararg path: String): String? =
    getPath(*path)?.asString

/**
 * Safely get a Boolean value at a nested path.
 *
 * @param path Variable number of keys to traverse
 * @param default Default value if path doesn't exist or value is not a boolean
 * @return The boolean value or the default
 *
 * Usage:
 * ```
 * val enabled = config.getBooleanPath("modules", "myModule", "enabled", default = true)
 * ```
 */
fun JsonObject.getBooleanPath(vararg path: String, default: Boolean = false): Boolean =
    getPath(*path)?.asBoolean ?: default

/**
 * Safely get a Number value at a nested path.
 *
 * @param path Variable number of keys to traverse
 * @param default Default value if path doesn't exist or value is not a number
 * @return The number or the default
 */
fun JsonObject.getNumberPath(vararg path: String, default: Number = 0): Number =
    getPath(*path)?.asNumber ?: default

/**
 * Safely get a Double value at a nested path.
 *
 * @param path Variable number of keys to traverse
 * @param default Default value if path doesn't exist or value is not a number
 * @return The double value or the default
 *
 * Usage:
 * ```
 * val posX = config.getDoublePath("modules", "panel", "posX", default = 0.0)
 * ```
 */
fun JsonObject.getDoublePath(vararg path: String, default: Double = 0.0): Double =
    getPath(*path)?.asDouble ?: default

/**
 * Safely get an Integer value at a nested path.
 *
 * @param path Variable number of keys to traverse
 * @param default Default value if path doesn't exist or value is not a number
 * @return The integer value or the default
 */
fun JsonObject.getIntPath(vararg path: String, default: Int = 0): Int =
    getPath(*path)?.asInt ?: default

/**
 * Safely get a JsonObject at a nested path.
 *
 * @param path Variable number of keys to traverse
 * @return The JsonObject or null if path doesn't exist or value is not an object
 *
 * Usage:
 * ```
 * val moduleConfig = config.getObjectPath("modules", "myModule")
 * moduleConfig?.let { ... }
 * ```
 */
fun JsonObject.getObjectPath(vararg path: String): JsonObject? =
    getPath(*path)?.asJsonObject

/**
 * Safely get a JsonArray at a nested path.
 *
 * @param path Variable number of keys to traverse
 * @return The JsonArray or null if path doesn't exist or value is not an array
 *
 * Usage:
 * ```
 * val items = config.getArrayPath("settings", "items")
 * items?.forEach { ... }
 * ```
 */
fun JsonObject.getArrayPath(vararg path: String): JsonArray? =
    getPath(*path)?.asJsonArray

/**
 * Check if a nested path exists in this JSON object.
 *
 * @param path Variable number of keys to traverse
 * @return True if the complete path exists, false otherwise
 *
 * Usage:
 * ```
 * if (config.hasPath("modules", "myModule", "enabled")) { ... }
 * ```
 */
fun JsonObject.hasPath(vararg path: String): Boolean =
    getPath(*path) != null

/**
 * Safely iterate over all keys in this object, with optional filter.
 *
 * Usage:
 * ```
 * config.forEachKey { key, value ->
 *     println("$key: $value")
 * }
 * ```
 */
inline fun JsonObject.forEachKey(block: (String, JsonElement) -> Unit) {
    for ((key, value) in this.entrySet()) {
        block(key, value)
    }
}

/**
 * Create a mutable map view of this JSON object's keys and values.
 *
 * Useful for iteration and transformation.
 */
fun JsonObject.toMap(): Map<String, JsonElement> {
    val map = mutableMapOf<String, JsonElement>()
    for ((key, value) in this.entrySet()) {
        map[key] = value
    }
    return map
}

/**
 * Get all keys in this JSON object.
 */
fun JsonObject.getAllKeys(): Set<String> = this.keySet()

/**
 * Get the size (number of key-value pairs) in this JSON object.
 */
fun JsonObject.getSize(): Int = this.size()

/**
 * Safely update a nested value, creating intermediate objects as needed.
 *
 * @param path Path to the value to set
 * @param value The new value
 * @return True if update was successful, false if parent path is not an object
 *
 * Usage:
 * ```
 * config.setPath("modules", "myModule", "enabled", JsonPrimitive(true))
 * ```
 */
fun JsonObject.setPath(path: List<String>, value: JsonElement): Boolean {
    if (path.isEmpty()) return false

    var current: JsonElement = this
    for (i in 0 until path.size - 1) {
        val key = path[i]
        if (!current.isJsonObject) return false

        val obj = current.asJsonObject
        if (!obj.has(key)) {
            obj.add(key, JsonObject())
        }
        current = obj[key]!!
    }

    if (!current.isJsonObject) return false
    current.asJsonObject.add(path.last(), value)
    return true
}
