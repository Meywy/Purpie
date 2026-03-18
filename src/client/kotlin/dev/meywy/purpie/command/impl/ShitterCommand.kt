package dev.meywy.purpie.command.impl

import com.mojang.brigadier.arguments.StringArgumentType
import dev.meywy.purpie.handlers.ShitterHandler
import dev.meywy.purpie.command.BaseCommand
import dev.meywy.purpie.command.CommandNodeBuilder

/**
 * Shitter list command
 * Delegates all logic to ShitterHandler
 */
object ShitterCommand : BaseCommand("shitter") {
    
    override fun CommandNodeBuilder.build() {
        // /shitter add <target> <reason>
        literal("add") {
            argument("target", StringArgumentType.word()) {
                argument("reason", StringArgumentType.greedyString()) {
                    runs { ctx ->
                        val target = StringArgumentType.getString(ctx, "target")
                        val reason = StringArgumentType.getString(ctx, "reason")
                        ShitterHandler.addShitter(target, reason)
                    }
                }
            }
        }
        
        // /shitter remove <target>
        literal("remove") {
            argument("target", StringArgumentType.word()) {
                runs { ctx ->
                    val target = StringArgumentType.getString(ctx, "target")
                    ShitterHandler.removeShitter(target)
                }
            }
        }
        
        // /shitter list [page]
        literal("list") {
            runs { ctx ->
                ShitterHandler.listShitter(1    )
            }
            
            argument("page", StringArgumentType.word()) {
                runs { ctx ->
                    val page = StringArgumentType.getString(ctx, "page").toIntOrNull() ?: 1
                    ShitterHandler.listShitter(page)
                }
            }
        }
    }
}
