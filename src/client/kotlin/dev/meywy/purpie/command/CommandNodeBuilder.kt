package dev.meywy.purpie.command

import com.mojang.brigadier.Command
import com.mojang.brigadier.arguments.ArgumentType
import com.mojang.brigadier.builder.ArgumentBuilder
import com.mojang.brigadier.context.CommandContext
import com.mojang.brigadier.suggestion.SuggestionProvider
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource

/**
 * DSL wrapper around Brigadier command builder for a more Kotlin-friendly syntax.
 * Simplifies building client-side commands with nested literals and arguments.
 */
class CommandNodeBuilder(private val builder: ArgumentBuilder<FabricClientCommandSource, *>) {
    
    /**
     * Execute the given block when this command node is executed.
     */
    fun runs(block: (CommandContext<FabricClientCommandSource>) -> Unit) {
        builder.executes { context ->
            block(context)
            Command.SINGLE_SUCCESS
        }
    }

    /**
     * Add a literal subcommand with optional further building.
     */
    fun literal(name: String, block: (CommandNodeBuilder.() -> Unit)? = null) {
        val subNode = ClientCommandManager.literal(name)
        val subBuilder = CommandNodeBuilder(subNode)
        if (block != null) {
            subBuilder.block()
        }
        builder.then(subNode)
    }

    /**
     * Add an argument with a specified type and optional further building.
     */
    fun <T> argument(name: String, type: ArgumentType<T>, block: (CommandNodeBuilder.() -> Unit)? = null) {
        val argNode = ClientCommandManager.argument(name, type)
        val subBuilder = CommandNodeBuilder(argNode)
        if (block != null) {
            subBuilder.block()
        }
        builder.then(argNode)
    }

    /**
     * Set suggestion provider for this node.
     */
    fun suggests(provider: SuggestionProvider<FabricClientCommandSource>) {
        if (builder is com.mojang.brigadier.builder.RequiredArgumentBuilder<*, *>) {
            @Suppress("UNCHECKED_CAST")
            (builder as com.mojang.brigadier.builder.RequiredArgumentBuilder<FabricClientCommandSource, *>).suggests(provider)
        }
    }

    /**
     * Add suggestions from a lambda that returns an Iterable of strings.
     */
    fun suggests(strings: () -> Iterable<String>) {
        suggests(SuggestionProvider { _, builder ->
            strings().forEach { builder.suggest(it) }
            builder.buildFuture()
        })
    }

    /**
     * Set a requirement that must be satisfied for this command to be available.
     */
    fun requires(condition: (FabricClientCommandSource) -> Boolean) {
        builder.requires(condition)
    }
}
