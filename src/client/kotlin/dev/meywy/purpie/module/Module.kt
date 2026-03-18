package dev.meywy.purpie.module

import net.minecraft.client.gui.GuiGraphics

abstract class Module(
    val name: String,
    val description: String,
    val category: Category
) {
    var enabled: Boolean = false
    
    enum class Category {
        DUNGEONS,
        RENDER,
        MISC
    }
    
    // Lifecycle hooks - override in subclasses
    open fun onEnable() {}
    open fun onDisable() {}
    open fun onTick() {}
    open fun onRender(context: GuiGraphics, tickDelta: Float) {}
}
