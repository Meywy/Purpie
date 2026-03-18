package dev.meywy.purpie.config

import com.google.gson.*
import net.minecraft.client.Minecraft
import org.slf4j.LoggerFactory
import java.io.File
import com.google.gson.JsonArray

object ConfigManager {
    private val logger = LoggerFactory.getLogger("PurpieConfig")
    private val gson = GsonBuilder()
        .setPrettyPrinting()
        .create()
    
    private val configDir = File(
        Minecraft.getInstance().gameDirectory,
        "config/purpie"
    )
    
    private val configFile = File(configDir, "config.json")
    private var configData: JsonObject = JsonObject()
    
    init {
        load()
    }
    
    fun load() {
        if (!configDir.exists()) {
            configDir.mkdirs()
        }
        
        if (configFile.exists()) {
            try {
                val content = configFile.readText()
                configData = JsonParser.parseString(content).asJsonObject
                logger.info("Loaded config from ${configFile.absolutePath}")
            } catch (e: Exception) {
                logger.error("Failed to load config", e)
                configData = JsonObject()
            }
        } else {
            logger.info("No config file found, using defaults")
            configData = JsonObject()
        }
    }
    
    fun save() {
        try {
            configFile.writeText(gson.toJson(configData))
            logger.info("Saved config to ${configFile.absolutePath}")
        } catch (e: Exception) {
            logger.error("Failed to save config", e)
        }
    }
    
    // Get module settings object
    fun getModuleSettings(moduleName: String): JsonObject {
        if (!configData.has("modules")) {
            configData.add("modules", JsonObject())
        }
        
        val modules = configData.getAsJsonObject("modules")
        if (!modules.has(moduleName)) {
            modules.add(moduleName, JsonObject())
        }
        
        return modules.getAsJsonObject(moduleName)
    }
    
    // Serialize settings class to JSON
    fun saveModuleSettings(moduleName: String, settings: Any) {
        val json = gson.toJsonTree(settings)
        val modules = configData.getAsJsonObject("modules")
        modules.add(moduleName, json)
        save()
    }
    
    // Deserialize JSON to settings class
    fun <T> loadModuleSettings(moduleName: String, defaultSettings: T, clazz: Class<T>): T {
        val settingsJson = getModuleSettings(moduleName)
        return try {
            gson.fromJson(settingsJson, clazz) ?: defaultSettings
        } catch (e: Exception) {
            logger.warn("Failed to load settings for $moduleName, using defaults", e)
            defaultSettings
        }
    }
    
    // ==================== Backend Auth ====================
    
    fun saveToken(token: String) {
        val authData = if (configData.has("auth")) configData.getAsJsonObject("auth") else JsonObject()
        authData.addProperty("token", token)
        authData.addProperty("savedAt", System.currentTimeMillis())
        configData.add("auth", authData)
        save()
    }
    
    fun getToken(): String? {
        return try {
            if (configData.has("auth")) {
                configData.getAsJsonObject("auth").get("token")?.asString
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }
    
    fun clearToken() {
        configData.remove("auth")
        save()
    }
    
    fun isTokenValid(): Boolean {
        return getToken() != null
    }
    
    // ==================== List Cache ====================
    
    fun saveCachedList(listJson: String) {
        try {
            val cacheData = if (configData.has("cache")) configData.getAsJsonObject("cache") else JsonObject()
            cacheData.addProperty("cachedList", listJson)
            cacheData.addProperty("cachedAt", System.currentTimeMillis())
            configData.add("cache", cacheData)
            save()
        } catch (e: Exception) {
            logger.error("Failed to cache list", e)
        }
    }
    
    fun getCachedList(): String? {
        return try {
            if (configData.has("cache")) {
                configData.getAsJsonObject("cache").get("cachedList")?.asString
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }
    
    // ==================== Pending Requests ====================
    
    fun addPendingRequest(ign: String, reason: String) {
        try {
            val requestsArray = if (configData.has("pendingRequests")) {
                configData.get("pendingRequests").asJsonArray
            } else {
                JsonArray()
            }
            
            val request = JsonObject()
            request.addProperty("ign", ign)
            request.addProperty("reason", reason)
            request.addProperty("timestamp", System.currentTimeMillis())
            
            requestsArray.add(request)
            configData.add("pendingRequests", requestsArray)
            save()
        } catch (e: Exception) {
            logger.error("Failed to add pending request", e)
        }
    }
    
    fun getPendingRequests(): List<Pair<String, String>> {
        return try {
            if (configData.has("pendingRequests")) {
                configData.get("pendingRequests").asJsonArray.mapNotNull { element ->
                    val obj = element.asJsonObject
                    val ign = obj.get("ign")?.asString
                    val reason = obj.get("reason")?.asString
                    if (ign != null && reason != null) Pair(ign, reason) else null
                }
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            logger.error("Failed to get pending requests", e)
            emptyList()
        }
    }
    
    fun hasPendingRequests(): Boolean {
        return getPendingRequests().isNotEmpty()
    }
    
    fun removePendingRequest(index: Int) {
        try {
            if (configData.has("pendingRequests")) {
                val requestsArray = configData.get("pendingRequests").asJsonArray
                if (index in 0 until requestsArray.size()) {
                    requestsArray.remove(index)
                    save()
                }
            }
        } catch (e: Exception) {
            logger.error("Failed to remove pending request", e)
        }
    }
    
    fun clearAllPendingRequests() {
        try {
            configData.remove("pendingRequests")
            save()
        } catch (e: Exception) {
            logger.error("Failed to clear pending requests", e)
        }
    }
}
