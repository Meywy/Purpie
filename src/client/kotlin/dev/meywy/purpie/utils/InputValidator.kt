package dev.meywy.purpie.utils

import org.slf4j.LoggerFactory

/**
 * Validates user inputs before sending to backend
 */
object InputValidator {
    private val logger = LoggerFactory.getLogger("InputValidator")
    
    // UUID pattern: xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx
    private val UUID_PATTERN = Regex("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$", RegexOption.IGNORE_CASE)
    
    // Username pattern: alphanumeric, underscores, max 16 chars (Minecraft limitation)
    private val USERNAME_PATTERN = Regex("^[a-zA-Z0-9_]{1,16}$")
    
    /**
     * Validate UUID format
     */
    fun isValidUUID(uuid: String): Boolean {
        return uuid.matches(UUID_PATTERN)
    }
    
    /**
     * Validate username format
     */
    fun isValidUsername(username: String): Boolean {
        return username.matches(USERNAME_PATTERN)
    }
    
    /**
     * Validate reason string (not empty, reasonable length)
     */
    fun isValidReason(reason: String): Boolean {
        val trimmed = reason.trim()
        return trimmed.isNotEmpty() && trimmed.length <= 500
    }
    
    /**
     * Validate page number
     */
    fun isValidPageNumber(page: Int): Boolean {
        return page >= 1
    }
    
    /**
     * Check if input looks like a UUID
     */
    fun looksLikeUUID(input: String): Boolean {
        return input.contains("-") && input.length == 36
    }
    
    /**
     * Get validation error message for UUID
     */
    fun getUUIDErrorMessage(uuid: String): String {
        return when {
            uuid.isEmpty() -> "UUID cannot be empty"
            !isValidUUID(uuid) -> "Invalid UUID format. Expected: xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx"
            else -> "Invalid UUID"
        }
    }
    
    /**
     * Get validation error message for username
     */
    fun getUsernameErrorMessage(username: String): String {
        return when {
            username.isEmpty() -> "Username cannot be empty"
            username.length > 16 -> "Username cannot exceed 16 characters"
            !isValidUsername(username) -> "Username can only contain alphanumeric characters and underscores"
            else -> "Invalid username"
        }
    }
    
    /**
     * Get validation error message for reason
     */
    fun getReasonErrorMessage(reason: String): String {
        return when {
            reason.trim().isEmpty() -> "Reason cannot be empty"
            reason.length > 500 -> "Reason cannot exceed 500 characters"
            else -> "Invalid reason"
        }
    }
}
