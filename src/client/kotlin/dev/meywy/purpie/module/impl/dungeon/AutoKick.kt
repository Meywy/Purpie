package dev.meywy.purpie.module.impl.dungeon

import dev.meywy.purpie.backend.websocket.WebSocketAPI
import dev.meywy.purpie.config.ConfigManager
import dev.meywy.purpie.module.Module
import dev.meywy.purpie.utils.ChatManager
import dev.meywy.purpie.utils.CommandUtils
import dev.meywy.purpie.utils.MojangAPI
import dev.meywy.purpie.utils.PartyTracker
import kotlinx.coroutines.*
import net.minecraft.network.chat.Component
import org.slf4j.LoggerFactory

/**
 * AutoKick Module - Automatically kicks players from party finder
 * if they are on the shitter list database.
 * 
 * Features:
 * - Detects party joins via chat message parsing
 * - Checks players against backend shitter list
 * - Automatically kicks when party leader (with 500ms delay)
 * - Shows warnings when not party leader
 * - Supports cancellation of pending kicks
 */
class AutoKick : Module(
    name = "AutoKick",
    description = "Automatically kicks shitter list players from party",
    category = Category.DUNGEONS
) {
    private val logger = LoggerFactory.getLogger("AutoKick")
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    
    // Pattern for detecting party joins
    private val partyJoinPattern = Regex("^((?:\\[[^]]*?])? ?)?(\\w{1,16}) joined the party\\.$")
    
    // Track pending kicks (username -> Job)
    private val pendingKicks = mutableMapOf<String, Job>()
    
    // Configuration
    private var notifyWhenNotLeader = true
    private var kickDelay = 500L
    private var playSoundOnKick = true
    private var autoDisableOffline = true
    
    override fun onEnable() {
        logger.info("AutoKick module enabled")
        loadConfig()
        
        // Check if backend is connected
        if (!WebSocketAPI.isConnected()) {
            ChatManager.warn("[AutoKick] Backend is offline! Module will not function.")
            if (autoDisableOffline) {
                enabled = false
                ChatManager.error("[AutoKick] Module auto-disabled due to backend offline")
            }
        }
    }
    
    override fun onDisable() {
        logger.info("AutoKick module disabled")
        
        // Cancel all pending kicks
        cancelAllPendingKicks()
    }
    
    /**
     * Called from AutoKickHandler when a chat message is received.
     * 
     * @param text The message text
     * @param component The full message component
     * @return true to cancel the message (hide it), false otherwise
     */
    fun onChatMessage(text: String, component: Component): Boolean {
        try {
            // Update party tracker with all messages
            PartyTracker.processChatMessage(text)
            
            // Check if this is a party join message
            val match = partyJoinPattern.find(text) ?: return false
            
            // Extract username (group 2 is the username without rank)
            val username = match.groupValues.getOrNull(2) ?: return false
            
            logger.debug("Detected party join: $username")
            
            // Process the join
            handlePartyJoin(username)
            
            // Don't cancel the message (let it display)
            return false
            
        } catch (e: Exception) {
            logger.error("Error processing chat message in AutoKick", e)
            return false
        }
    }
    
    /**
     * Handle a player joining the party.
     */
    private fun handlePartyJoin(username: String) {
        // Check if we're in a party
        if (!PartyTracker.isInParty()) {
            logger.debug("Not in party, ignoring join")
            return
        }
        
        // Check if we're party leader
        val isLeader = PartyTracker.isPartyLeader()
        
        logger.info("Player joined party: $username (we are leader: $isLeader)")
        
        // Start async check
        scope.launch {
            checkAndKickPlayer(username, isLeader)
        }
    }
    
    /**
     * Check if a player is on the shitter list and kick them if necessary.
     */
    private suspend fun checkAndKickPlayer(username: String, isLeader: Boolean) {
        try {
            // Step 1: Lookup player UUID
            logger.debug("Looking up UUID for: $username")
            
            val uuidResult = CompletableDeferred<String?>()
            withContext(Dispatchers.IO) {
                MojangAPI.getUUIDFromName(username) { uuid ->
                    uuidResult.complete(uuid)
                }
            }
            
            val uuid = uuidResult.await()
            
            if (uuid == null) {
                logger.warn("Failed to lookup UUID for: $username")
                ChatManager.warn("[AutoKick] Failed to lookup player: $username")
                return
            }
            
            logger.debug("UUID for $username: $uuid")
            
            // Step 2: Check shitter list
            logger.debug("Checking shitter list for: $username ($uuid)")
            
            val checkResult = CompletableDeferred<Boolean>()
            var shitterReason: String? = null
            var shitterAddedBy: String? = null
            
            WebSocketAPI.checkPlayerOnShitterList(uuid) { response ->
                    if (response == null) {
                        logger.warn("Shitter check failed for: $username")
                        checkResult.complete(false)
                    } else if (response.success && response.isOnList) {
                        shitterReason = response.reason
                        shitterAddedBy = response.addedBy
                        checkResult.complete(true)
                    } else {
                    checkResult.complete(false)
                }
            }
            
            val isOnList = checkResult.await()
            
            if (!isOnList) {
                logger.debug("Player $username is NOT on shitter list")
                return
            }
            
            logger.info("Player $username IS on shitter list! Reason: $shitterReason")
            
            // Step 3: Handle based on leader status
            if (!isLeader) {
                // NOT leader - show warning only
                if (notifyWhenNotLeader) {
                    withContext(Dispatchers.Default) {
                        ChatManager.warn("[AutoKick] ⚠ Warning: $username is on the shitter list!")
                        if (shitterReason != null) {
                            ChatManager.warn("[AutoKick] Reason: $shitterReason")
                        }
                        if (shitterAddedBy != null) {
                            ChatManager.warn("[AutoKick] Added by: $shitterAddedBy")
                        }
                    }
                }
                return
            }
            
            // IS leader - kick with delay
            withContext(Dispatchers.Default) {
                ChatManager.info("[AutoKick] Kicking $username in ${kickDelay}ms...")
                ChatManager.info("[AutoKick] Reason: ${shitterReason ?: "Unknown"}")
            }
            
            // Create cancellable job for the kick
            val kickJob = scope.launch {
                delay(kickDelay)
                
                // Execute kick
                CommandUtils.kickPlayer(username)
                
                withContext(Dispatchers.Default) {
                    ChatManager.success("[AutoKick] Kicked $username from party")
                    
                    if (playSoundOnKick) {
                        // TODO: Add sound effect
                    }
                }
                
                pendingKicks.remove(username)
            }
            
            pendingKicks[username] = kickJob
            
        } catch (e: Exception) {
            logger.error("Error checking/kicking player: $username", e)
            ChatManager.error("[AutoKick] Error processing $username: ${e.message}")
        }
    }
    
    /**
     * Cancel a pending kick for a specific player.
     */
    fun cancelPendingKick(username: String): Boolean {
        val job = pendingKicks.remove(username)
        if (job != null) {
            job.cancel()
            ChatManager.success("[AutoKick] Cancelled kick for $username")
            logger.info("Cancelled pending kick for: $username")
            return true
        }
        return false
    }
    
    /**
     * Cancel all pending kicks.
     */
    fun cancelAllPendingKicks() {
        val count = pendingKicks.size
        pendingKicks.values.forEach { it.cancel() }
        pendingKicks.clear()
        
        if (count > 0) {
            ChatManager.info("[AutoKick] Cancelled $count pending kicks")
            logger.info("Cancelled $count pending kicks")
        }
    }
    
    /**
     * Get list of players with pending kicks.
     */
    fun getPendingKicks(): Set<String> = pendingKicks.keys.toSet()
    
    /**
     * Load configuration from ConfigManager.
     */
    private fun loadConfig() {
        try {
            val config = ConfigManager.getConfig()
            val autoKickConfig = config.getAsJsonObject("autoKick")
            
            if (autoKickConfig != null) {
                enabled = autoKickConfig.get("enabled")?.asBoolean ?: false
                notifyWhenNotLeader = autoKickConfig.get("notifyWhenNotLeader")?.asBoolean ?: true
                kickDelay = autoKickConfig.get("kickDelay")?.asLong ?: 500L
                playSoundOnKick = autoKickConfig.get("playSoundOnKick")?.asBoolean ?: true
                autoDisableOffline = autoKickConfig.get("autoDisableOffline")?.asBoolean ?: true
                
                logger.debug("Loaded AutoKick config: enabled=$enabled, delay=$kickDelay")
            }
        } catch (e: Exception) {
            logger.warn("Failed to load AutoKick config, using defaults", e)
        }
    }
}
