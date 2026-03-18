package dev.meywy.purpie.commands

import dev.meywy.purpie.handlers.AuthHandler
import dev.meywy.purpie.command.BaseCommand
import dev.meywy.purpie.command.CommandNodeBuilder
import dev.meywy.purpie.PurpieClient

/**
 * Purpie main command
 * Handles GUI menu access and status
 * 
 * Note: Authentication is now automatic based on player UUID
 * No manual login command needed
 */
object PurpieCommand : BaseCommand("purpie") {
    
    override fun CommandNodeBuilder.build() {
        // /purpie - Opens the module menu GUI (default action)
        runs { ctx ->
            PurpieClient.openModuleMenu()
        }
        
        // /purpie logout
        literal("logout") {
            runs { ctx ->
                AuthHandler.logout()
            }
        }
        
        // /purpie status
        literal("status") {
            runs { ctx ->
                AuthHandler.status()
            }
        }
    }
}
