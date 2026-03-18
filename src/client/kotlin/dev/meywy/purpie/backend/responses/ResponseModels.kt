package dev.meywy.purpie.backend.responses

// Login Response
data class LoginResponse(
    val success: Boolean,
    val token: String? = null,
    val error: String? = null
)

// Add Shitter Response
data class AddShitterResponse(
    val success: Boolean,
    val message: String? = null,
    val data: AddShitterData? = null
)

data class AddShitterData(
    val uuid: String,
    val username: String,
    val reason: String,
    val addedBy: String,
    val addedByUUID: String
)

// Remove Shitter Response
data class RemoveShitterResponse(
    val success: Boolean,
    val message: String? = null,
    val data: RemoveShitterData? = null
)

data class RemoveShitterData(
    val uuid: String,
    val username: String,
    val removedBy: String,
    val removedByUUID: String
)

// Check Player Response
data class CheckPlayerResponse(
    val success: Boolean,
    val isOnList: Boolean,
    val username: String? = null,
    val reason: String? = null,
    val addedBy: String? = null,
    val error: String? = null
)

// List Shitter Response
data class ListShitterResponse(
    val success: Boolean,
    val data: ListShitterData? = null,
    val error: String? = null
)

data class ListShitterData(
    val entries: List<ShitterEntry>,
    val currentPage: Int,
    val totalPages: Int,
    val totalCount: Int
)

data class ShitterEntry(
     val uuid: String,
     val username: String,
     val reason: String,
     val addedBy: String,
     val addedByUUID: String,
     val createdAt: String
)

// Get Party Members Response
data class GetPartyMembersResponse(
     val success: Boolean,
     val members: List<String>? = null,
     val message: String? = null,
     val error: String? = null
)
