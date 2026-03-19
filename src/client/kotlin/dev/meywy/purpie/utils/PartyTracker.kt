package dev.meywy.purpie.utils

import net.minecraft.client.Minecraft
import org.slf4j.LoggerFactory

/**
 * Utility for tracking party state and membership.
 * Monitors chat messages to maintain accurate party information.
 */
object PartyTracker {
    private val logger = LoggerFactory.getLogger("PartyTracker")
    
    private val members = mutableSetOf<String>()
    private var isLeader = false
    private var inParty = false
    
    // Regex patterns for party chat messages
    private val partyJoinPattern = Regex("^((?:\\[[^]]*?])? ?)?(\\w{1,16}) joined the party\\.$")
    private val partyLeavePattern = Regex("^((?:\\[[^]]*?])? ?)?(\\w{1,16}) has left the party\\.$")
    private val partyKickedPattern = Regex("^((?:\\[[^]]*?])? ?)?(\\w{1,16}) has been removed from the party\\.$")
    private val joinedOtherParty = Regex("^You have joined ((?:\\[[^]]*?])? ?)?(\\w{1,16})'s party!$")
    private val createdParty = Regex("^You have created a party!$")
    private val partyDisbanded = Regex("^The party was disbanded|^You left the party\\.$")
    private val becameLeader = Regex("^The party was transferred to you|^You have been promoted to Party Leader$")
    private val transferredLeader = Regex("^The party was transferred to ((?:\\[[^]]*?])? ?)?(\\w{1,16})")
    
    /**
     * Process a chat message to update party state.
     * Should be called for every incoming chat message.
     * 
     * @param message The chat message text
     */
    fun processChatMessage(message: String) {
        try {
            when {
                // Player joined party
                partyJoinPattern.matches(message) -> {
                    val match = partyJoinPattern.find(message)
                    val username = match?.groupValues?.get(2)
                    if (username != null) {
                        members.add(username)
                        inParty = true
                        logger.debug("Player joined party: $username (total: ${members.size})")
                    }
                }
                
                // Player left party
                partyLeavePattern.matches(message) -> {
                    val match = partyLeavePattern.find(message)
                    val username = match?.groupValues?.get(2)
                    if (username != null) {
                        members.remove(username)
                        logger.debug("Player left party: $username (remaining: ${members.size})")
                    }
                }
                
                // Player was kicked
                partyKickedPattern.matches(message) -> {
                    val match = partyKickedPattern.find(message)
                    val username = match?.groupValues?.get(2)
                    if (username != null) {
                        members.remove(username)
                        logger.debug("Player kicked from party: $username (remaining: ${members.size})")
                    }
                }
                
                // You joined another player's party (NOT leader)
                joinedOtherParty.matches(message) -> {
                    val match = joinedOtherParty.find(message)
                    val leaderName = match?.groupValues?.get(2)
                    members.clear()
                    if (leaderName != null) {
                        members.add(leaderName)
                    }
                    isLeader = false
                    inParty = true
                    logger.debug("Joined party as member (leader: $leaderName)")
                }
                
                // You created a party (YOU are leader)
                createdParty.matches(message) -> {
                    members.clear()
                    isLeader = true
                    inParty = true
                    logger.debug("Created party as leader")
                }
                
                // Party disbanded or you left
                partyDisbanded.find(message) != null -> {
                    members.clear()
                    isLeader = false
                    inParty = false
                    logger.debug("Party disbanded or left")
                }
                
                // You became party leader
                becameLeader.find(message) != null -> {
                    isLeader = true
                    logger.debug("Became party leader")
                }
                
                // Leadership transferred to someone else
                transferredLeader.matches(message) -> {
                    val match = transferredLeader.find(message)
                    val newLeader = match?.groupValues?.get(2)
                    val localPlayerName = Minecraft.getInstance().player?.name?.string
                    isLeader = (newLeader == localPlayerName)
                    logger.debug("Leadership transferred to: $newLeader (you are leader: $isLeader)")
                }
            }
        } catch (e: Exception) {
            logger.error("Error processing party chat message", e)
        }
    }
    
    /**
     * Check if the local player is currently in a party.
     */
    fun isInParty(): Boolean = inParty
    
    /**
     * Check if the local player is the party leader.
     */
    fun isPartyLeader(): Boolean = isLeader && inParty
    
    /**
     * Get the list of current party members (excluding self).
     */
    fun getPartyMembers(): Set<String> = members.toSet()
    
    /**
     * Get the total party size (including self if in party).
     */
    fun getPartySize(): Int = if (inParty) members.size + 1 else 0
    
    /**
     * Manually set party leader status (for testing or edge cases).
     */
    fun setLeaderStatus(leader: Boolean) {
        isLeader = leader
        logger.debug("Manually set leader status: $leader")
    }
    
    /**
     * Reset all party tracking state.
     */
    fun reset() {
        members.clear()
        isLeader = false
        inParty = false
        logger.debug("Party tracker reset")
    }
}
