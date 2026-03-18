package dev.meywy.purpie.ui.screen

import dev.meywy.purpie.PurpieClient
import dev.meywy.purpie.module.Module
import dev.meywy.purpie.config.ConfigManager
import dev.meywy.purpie.ui.hud.ConnectionStatusElement
import net.minecraft.client.gui.GuiGraphics
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.network.chat.Component

/**
 * Module manager GUI with draggable category panels.
 * Features:
 * - Draggable panels organized by category
 * - Left-click to toggle modules on/off
 * - Right-click panel header to collapse/expand
 * - Scrollable lists for long module lists
 */
class ModuleMenuScreen : Screen(Component.literal("Purpie Module Manager")) {
    
    private val panels = mutableListOf<Panel>()
    private val connectionStatusElement = ConnectionStatusElement()
    
    init {
        PurpieClient.logger.info("ModuleMenuScreen instantiated")
    }
    
    override fun init() {
        super.init()
        PurpieClient.logger.info("ModuleMenuScreen.init() called - Screen size: ${this.width}x${this.height}")
        
        // Create panels for each category that has modules
        panels.clear()
        var xOffset = 20
        
        Module.Category.entries.forEach { category ->
            if (Module.Category.entries.indexOf(category) > 0) {
                xOffset += 140
            }
            panels.add(Panel(category, xOffset, 20))
        }
    }
    
    override fun render(guiGraphics: GuiGraphics, mouseX: Int, mouseY: Int, partialTick: Float) {
        // Render semi-transparent dark background
        guiGraphics.fillGradient(0, 0, this.width, this.height, 0xAA000000.toInt(), 0xAA000000.toInt())
        
        // Render connection status element
        connectionStatusElement.render(guiGraphics, partialTick)
        
        // Render all panels
        panels.forEach { panel ->
            panel.render(guiGraphics, mouseX, mouseY)
        }
    }
    
    override fun mouseScrolled(mouseX: Double, mouseY: Double, horizontal: Double, vertical: Double): Boolean {
        val mx = mouseX.toInt()
        val my = mouseY.toInt()
        
        // Check which panel the scroll is over
        panels.asReversed().forEach { panel ->
            if (panel.mouseScrolled(mx, my, vertical)) {
                return true
            }
        }
        
        return super.mouseScrolled(mouseX, mouseY, horizontal, vertical)
    }
    
    override fun mouseClicked(mouseButtonEvent: MouseButtonEvent, bl: Boolean): Boolean {
        // Get mouse position from current event
        val mx = mouseButtonEvent.x()
        val my = mouseButtonEvent.y()
        val button = mouseButtonEvent.button()
        
        PurpieClient.logger.debug("Mouse clicked at ($mx, $my) button=$button")
        
        // Check if connection status element was clicked first
        if (connectionStatusElement.onMouseDown(mx.toDouble(), my.toDouble())) {
            return true
        }
        
        // Reverse order so top panels get priority
        panels.asReversed().forEach { panel ->
            PurpieClient.logger.debug("Checking panel at (${panel.x}, ${panel.y}) size=(120, varies)")
            if (panel.isMouseInPanel(mx.toInt(), my.toInt())) {
                PurpieClient.logger.debug("Mouse is in panel!")
                if (panel.mouseClicked(mx.toInt(), my.toInt(), button)) {
                    PurpieClient.logger.debug("Panel handled click")
                    // Save config after any change
                    ConfigManager.save()
                    return true
                }
            }
        }
        
        return super.mouseClicked(mouseButtonEvent, bl)
    }
    
    override fun mouseReleased(mouseButtonEvent: MouseButtonEvent): Boolean {
        val button = mouseButtonEvent.button()
        
        // Handle connection status element mouse release
        connectionStatusElement.onMouseUp()
        
        panels.forEach { panel ->
            panel.mouseReleased(button)
        }
        
        return super.mouseReleased(mouseButtonEvent)
    }
    
    override fun mouseMoved(mouseX: Double, mouseY: Double) {
        // Handle connection status element mouse movement (for dragging)
        connectionStatusElement.onMouseMove(mouseX, mouseY)
        super.mouseMoved(mouseX, mouseY)
    }
    
    override fun shouldCloseOnEsc(): Boolean = true
    
    override fun isPauseScreen(): Boolean = false
    
    override fun onClose() {
        PurpieClient.logger.info("ModuleMenuScreen closed, saving config")
        ConfigManager.save()
        super.onClose()
    }
}
