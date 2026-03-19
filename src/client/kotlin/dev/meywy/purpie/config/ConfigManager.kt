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
        val modules = configData.getObjectPath("modules") ?: JsonObject().also { configData.add("modules", it) }
        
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
        val authData = configData.getObjectPath("auth") ?: JsonObject().also { configData.add("auth", it) }
        authData.addProperty("token", token)
        authData.addProperty("savedAt", System.currentTimeMillis())
        save()
    }
    
    fun getToken(): String? {
        return try {
            configData.getStringPath("auth", "token")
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
            val cacheData = configData.getObjectPath("cache") ?: JsonObject().also { configData.add("cache", it) }
            cacheData.addProperty("cachedList", listJson)
            cacheData.addProperty("cachedAt", System.currentTimeMillis())
            save()
        } catch (e: Exception) {
            logger.error("Failed to cache list", e)
        }
    }
    
    fun getCachedList(): String? {
        return try {
            configData.getStringPath("cache", "cachedList")
        } catch (e: Exception) {
            null
        }
    }
    
    // ==================== Pending Requests ====================
    
    fun addPendingRequest(ign: String, reason: String) {
        try {
            val requestsArray = configData.getArrayPath("pendingRequests") ?: JsonArray().also { configData.add("pendingRequests", it) }
            
            val request = JsonObject()
            request.addProperty("ign", ign)
            request.addProperty("reason", reason)
            request.addProperty("timestamp", System.currentTimeMillis())
            
            requestsArray.add(request)
            save()
        } catch (e: Exception) {
            logger.error("Failed to add pending request", e)
        }
    }
    
    fun getPendingRequests(): List<Pair<String, String>> {
        return try {
            configData.getArrayPath("pendingRequests")?.mapNotNull { element ->
                val obj = element.asJsonObject
                val ign = obj.get("ign")?.asString
                val reason = obj.get("reason")?.asString
                if (ign != null && reason != null) Pair(ign, reason) else null
            } ?: emptyList()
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
            configData.getArrayPath("pendingRequests")?.let { requestsArray ->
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
    
    // ==================== AutoKick Module Config ====================
    
    /**
     * Get the full config object for direct access.
     */
    fun getConfig(): JsonObject = configData
    
    /**
     * Initialize default AutoKick configuration if not present.
     */
    fun initAutoKickConfig() {
        if (!configData.has("autoKick")) {
            val autoKickConfig = JsonObject()
            autoKickConfig.addProperty("enabled", false)
            autoKickConfig.addProperty("notifyWhenNotLeader", true)
            autoKickConfig.addProperty("kickDelay", 500)
            autoKickConfig.addProperty("playSoundOnKick", true)
            autoKickConfig.addProperty("autoDisableOffline", true)
            
            configData.add("autoKick", autoKickConfig)
            save()
            logger.info("Initialized default AutoKick configuration")
        }
    }
    
    /**
     * Update AutoKick enabled status.
     */
    fun setAutoKickEnabled(enabled: Boolean) {
        val autoKickConfig = configData.getObjectPath("autoKick") ?: JsonObject().also {
            configData.add("autoKick", it)
        }
        autoKickConfig.addProperty("enabled", enabled)
        save()
    }
    
    /**
     * Get AutoKick enabled status.
     */
    fun isAutoKickEnabled(): Boolean {
        return configData.getObjectPath("autoKick")?.get("enabled")?.asBoolean ?: false
    }
}
