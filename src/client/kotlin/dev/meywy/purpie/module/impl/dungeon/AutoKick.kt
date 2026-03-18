package dev.meywy.purpie.module.impl.dungeon

import dev.meywy.purpie.backend.websocket.WebSocketAPI
import dev.meywy.purpie.module.Module
import dev.meywy.purpie.utils.ChatManager
import dev.meywy.purpie.utils.HypixelAPI
import dev.meywy.purpie.utils.LocationUtil
import dev.meywy.purpie.utils.MojangAPI
import dev.meywy.purpie.utils.PartyUtil
import net.minecraft.client.Minecraft
import org.slf4j.LoggerFactory
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit

/**
 * AutoKick Module
 * Automatically kicks players on the shitter list from your dungeon party
 * Only active in Dungeon Hub
 * Uses periodic polling to check party members via Hypixel API
 */
class AutoKick : Module(
	name = "Auto Kick",
	description = "Automatically kicks shitter list members from your party",
	category = Category.DUNGEONS
) {
	private val logger = LoggerFactory.getLogger("AutoKick")
	private val scheduler: ScheduledExecutorService = Executors.newScheduledThreadPool(1)
	
	private var pollTask: Any? = null
	private val trackedPlayers = mutableSetOf<String>() // UUIDs of players we've already processed
	
	private companion object {
		// Poll every 5 seconds to check for new party members
		private const val POLL_INTERVAL_SECONDS = 5L
	}
	
	override fun onEnable() {
		logger.info("AutoKick enabled")
		ChatManager.info("AutoKick enabled - shitter list members will be kicked")
		
		// Start periodic polling for party members
		startPartyPolling()
	}
	
	override fun onDisable() {
		logger.info("AutoKick disabled")
		ChatManager.info("AutoKick disabled")
		
		// Stop polling
		stopPartyPolling()
		trackedPlayers.clear()
	}
	
	/**
	 * Start periodic polling of party members
	 */
	private fun startPartyPolling() {
		if (pollTask != null) {
			logger.warn("Poll task already running")
			return
		}
		
		pollTask = scheduler.scheduleAtFixedRate({
			try {
				checkPartyMembers()
			} catch (e: Exception) {
				logger.error("Error during party polling", e)
			}
		}, POLL_INTERVAL_SECONDS, POLL_INTERVAL_SECONDS, TimeUnit.SECONDS)
		
		logger.debug("Party polling started")
	}
	
	/**
	 * Stop periodic polling of party members
	 */
	private fun stopPartyPolling() {
		if (pollTask != null) {
			val task = pollTask as? java.util.concurrent.ScheduledFuture<*>
			task?.cancel(false)
			pollTask = null
			logger.debug("Party polling stopped")
		}
	}
	
	/**
	 * Check current party members and kick anyone on shitter list
	 */
	private fun checkPartyMembers() {
		// Check if module is still enabled
		if (!enabled) {
			return
		}
		
		// TODO: Once we implement proper Dungeon Hub detection, uncomment this
		// For now, we'll run polls everywhere since the backend will handle filtering
		// if (!LocationUtil.isDungeonHub()) {
		// 	return
		// }
		
		// Get current player's UUID
		val playerUUID = HypixelAPI.getPlayerUUID() ?: run {
			logger.debug("Could not get player UUID")
			return
		}
		
		logger.debug("Checking party members for player: $playerUUID")
		
		// Fetch party members via backend (which uses Hypixel API)
		WebSocketAPI.getPartyMembers(playerUUID) { response ->
			if (response == null) {
				logger.debug("Failed to fetch party members (null response)")
				return@getPartyMembers
			}
			
			if (!response.success) {
				logger.debug("Failed to fetch party members: ${response.message}")
				return@getPartyMembers
			}
			
			val members = response.members ?: emptyList()
			logger.debug("Found ${members.size} party members")
			
			// Check each member and kick if on shitter list
			for (memberUUID in members) {
				// Skip if we've already processed this player
				if (memberUUID in trackedPlayers) {
					logger.debug("Already processed member: $memberUUID")
					continue
				}
				
				// Mark as tracked
				trackedPlayers.add(memberUUID)
				
				// Check if member is on shitter list
				processMember(memberUUID)
			}
		}
	}
	
	/**
	 * Process a single party member - check if on shitter list and kick if needed
	 */
	private fun processMember(memberUUID: String) {
		logger.debug("Processing party member: $memberUUID")
		
		// Get member's username first (for the kick command and message)
		MojangAPI.getNameFromUUID(memberUUID) { playerName ->
			if (playerName == null) {
				logger.debug("Could not resolve name for UUID: $memberUUID")
				return@getNameFromUUID
			}
			
			// Check if player is on shitter list
			WebSocketAPI.checkPlayerOnShitterList(memberUUID) { response ->
				if (response == null) {
					logger.debug("Failed to check shitter list for: $playerName")
					return@checkPlayerOnShitterList
				}
				
				if (!response.success) {
					logger.debug("Shitter list check failed for: $playerName")
					return@checkPlayerOnShitterList
				}
				
				// Kick if on list
				if (response.isOnList) {
					logger.info("Player on shitter list, attempting kick: $playerName (UUID: $memberUUID)")
					val kicked = PartyUtil.kickFromParty(playerName)
					
					if (kicked) {
						ChatManager.raw("${playerName} Kicked")
						logger.info("Auto-kicked player: $playerName (Reason: ${response.reason})")
					} else {
						logger.warn("Failed to execute kick command for: $playerName")
					}
				} else {
					logger.debug("$playerName is not on shitter list")
				}
			}
		}
	}
}
