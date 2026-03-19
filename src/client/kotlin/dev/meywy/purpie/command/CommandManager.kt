package dev.meywy.purpie.command

import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback
import dev.meywy.purpie.commands.PurpieCommand
import dev.meywy.purpie.command.impl.ShitterCommand
import dev.meywy.purpie.command.impl.AutoKickCommand

/**
 * Central command registry for Purpie.
 * Handles auto-discovery and registration of all commands.
 */
object CommandManager {
    private val commands = mutableSetOf<BaseCommand>()

    init {
        // Manual registration of commands (we'll add them here as they're created)
        // Using manual registration instead of reflection to avoid classpath scanning issues in dev environment
        commands.add(PurpieCommand)
        commands.add(ShitterCommand)
        commands.add(AutoKickCommand)
    }

    /**
     * Register all commands with the Fabric command system.
     * This should be called during client initialization.
     */
    fun registerAll() {
        ClientCommandRegistrationCallback.EVENT.register { dispatcher, _ ->
            commands.forEach { command ->
                val root = ClientCommandManager.literal(command.name)
                CommandNodeBuilder(root).apply { with(command) { build() } }
                dispatcher.register(root)
            }
        }
    }
}
