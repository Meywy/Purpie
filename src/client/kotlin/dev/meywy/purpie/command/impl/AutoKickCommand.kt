package dev.meywy.purpie.command.impl

import com.mojang.brigadier.arguments.StringArgumentType
import dev.meywy.purpie.command.BaseCommand
import dev.meywy.purpie.command.CommandNodeBuilder
import dev.meywy.purpie.config.ConfigManager
import dev.meywy.purpie.module.ModuleManager
import dev.meywy.purpie.module.impl.dungeon.AutoKick
import dev.meywy.purpie.utils.ChatManager
import dev.meywy.purpie.utils.PartyTracker

/**
 * AutoKick module command
 * Provides control over the AutoKick module
 */
object AutoKickCommand : BaseCommand("autokick") {
    
    override fun CommandNodeBuilder.build() {
        // /autokick (toggle status)
        runs { ctx ->
            val autoKick = getAutoKickModule()
            if (autoKick != null) {
                showStatus(autoKick)
            } else {
                ChatManager.error("[AutoKick] Module not found")
            }
        }
        
        // /autokick enable
        literal("enable") {
            runs { ctx ->
                val autoKick = getAutoKickModule()
                if (autoKick != null) {
                    if (!autoKick.enabled) {
                        autoKick.enabled = true
                        autoKick.onEnable()
                        ConfigManager.setAutoKickEnabled(true)
                        ChatManager.success("[AutoKick] Module enabled")
                    } else {
                        ChatManager.warn("[AutoKick] Module is already enabled")
                    }
                } else {
                    ChatManager.error("[AutoKick] Module not found")
                }
            }
        }
        
        // /autokick disable
        literal("disable") {
            runs { ctx ->
                val autoKick = getAutoKickModule()
                if (autoKick != null) {
                    if (autoKick.enabled) {
                        autoKick.enabled = false
                        autoKick.onDisable()
                        ConfigManager.setAutoKickEnabled(false)
                        ChatManager.success("[AutoKick] Module disabled")
                    } else {
                        ChatManager.warn("[AutoKick] Module is already disabled")
                    }
                } else {
                    ChatManager.error("[AutoKick] Module not found")
                }
            }
        }
        
        // /autokick toggle
        literal("toggle") {
            runs { ctx ->
                val autoKick = getAutoKickModule()
                if (autoKick != null) {
                    if (autoKick.enabled) {
                        autoKick.enabled = false
                        autoKick.onDisable()
                        ConfigManager.setAutoKickEnabled(false)
                        ChatManager.success("[AutoKick] Module disabled")
                    } else {
                        autoKick.enabled = true
                        autoKick.onEnable()
                        ConfigManager.setAutoKickEnabled(true)
                        ChatManager.success("[AutoKick] Module enabled")
                    }
                } else {
                    ChatManager.error("[AutoKick] Module not found")
                }
            }
        }
        
        // /autokick status
        literal("status") {
            runs { ctx ->
                val autoKick = getAutoKickModule()
                if (autoKick != null) {
                    showStatus(autoKick)
                } else {
                    ChatManager.error("[AutoKick] Module not found")
                }
            }
        }
        
        // /autokick cancel [player]
        literal("cancel") {
            runs { ctx ->
                val autoKick = getAutoKickModule()
                if (autoKick != null) {
                    autoKick.cancelAllPendingKicks()
                } else {
                    ChatManager.error("[AutoKick] Module not found")
                }
            }
            
            argument("player", StringArgumentType.word()) {
                runs { ctx ->
                    val player = StringArgumentType.getString(ctx, "player")
                    val autoKick = getAutoKickModule()
                    
                    if (autoKick != null) {
                        val cancelled = autoKick.cancelPendingKick(player)
                        if (!cancelled) {
                            ChatManager.warn("[AutoKick] No pending kick found for $player")
                        }
                    } else {
                        ChatManager.error("[AutoKick] Module not found")
                    }
                }
            }
        }
        
        // /autokick pending
        literal("pending") {
            runs { ctx ->
                val autoKick = getAutoKickModule()
                if (autoKick != null) {
                    val pending = autoKick.getPendingKicks()
                    if (pending.isEmpty()) {
                        ChatManager.info("[AutoKick] No pending kicks")
                    } else {
                        ChatManager.info("[AutoKick] Pending kicks (${pending.size}):")
                        pending.forEach { player ->
                            ChatManager.info("  §7- §f$player")
                        }
                    }
                } else {
                    ChatManager.error("[AutoKick] Module not found")
                }
            }
        }
        
        // /autokick party
        literal("party") {
            runs { ctx ->
                val inParty = PartyTracker.isInParty()
                val isLeader = PartyTracker.isPartyLeader()
                val members = PartyTracker.getPartyMembers()
                val size = PartyTracker.getPartySize()
                
                ChatManager.info("[AutoKick] Party Status:")
                ChatManager.info("  §7In Party: §f${if (inParty) "§aYes" else "§cNo"}")
                ChatManager.info("  §7Party Leader: §f${if (isLeader) "§aYes" else "§cNo"}")
                ChatManager.info("  §7Party Size: §f$size")
                if (members.isNotEmpty()) {
                    ChatManager.info("  §7Members:")
                    members.forEach { member ->
                        ChatManager.info("    §7- §f$member")
                    }
                }
            }
        }
    }
    
    /**
     * Get the AutoKick module instance.
     */
    private fun getAutoKickModule(): AutoKick? {
        return ModuleManager.getModule("AutoKick") as? AutoKick
    }
    
    /**
     * Show the current status of the AutoKick module.
     */
    private fun showStatus(autoKick: AutoKick) {
        ChatManager.info("§5[AutoKick] Status:")
        ChatManager.info("  §7Enabled: ${if (autoKick.enabled) "§aYes" else "§cNo"}")
        
        val pending = autoKick.getPendingKicks()
        if (pending.isNotEmpty()) {
            ChatManager.info("  §7Pending Kicks: §f${pending.size}")
        }
        
        val inParty = PartyTracker.isInParty()
        val isLeader = PartyTracker.isPartyLeader()
        ChatManager.info("  §7In Party: ${if (inParty) "§aYes" else "§cNo"}")
        if (inParty) {
            ChatManager.info("  §7Party Leader: ${if (isLeader) "§aYes" else "§cNo"}")
        }
    }
}
