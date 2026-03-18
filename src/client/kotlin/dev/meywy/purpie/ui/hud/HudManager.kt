package dev.meywy.purpie.ui.hud

import net.minecraft.client.gui.GuiGraphics
import org.slf4j.LoggerFactory

object HudManager {
    private val logger = LoggerFactory.getLogger("PurpieHudManager")
    private val elements = mutableMapOf<String, HudElement>()
    var editMode = false
    
    fun addElement(element: HudElement) {
        elements[element.elementId] = element
        logger.info("Added HUD element: ${element.elementId}")
    }
    
    fun removeElement(elementId: String) {
        elements.remove(elementId)
        logger.info("Removed HUD element: $elementId")
    }
    
    fun getElement(elementId: String): HudElement? = elements[elementId]
    
    fun render(context: GuiGraphics, tickDelta: Float) {
        // Draw all HUD elements
        elements.values.forEach { element ->
            element.render(context, tickDelta)
            
            // In edit mode, draw green border
            if (editMode) {
                drawBorder(context, element, 0xFF00FF00.toInt())
            }
        }
    }
    
    fun toggleEditMode() {
        editMode = !editMode
        logger.info("HUD Edit Mode: ${if (editMode) "ON" else "OFF"}")
    }
    
    fun onMouseDown(mouseX: Double, mouseY: Double): Boolean {
        if (!editMode) return false
        
        elements.values.forEach { element ->
            if (element.onMouseDown(mouseX, mouseY)) {
                return true
            }
        }
        return false
    }
    
    fun onMouseUp(): Boolean {
        var handled = false
        elements.values.forEach { element ->
            if (element.onMouseUp()) {
                handled = true
            }
        }
        return handled
    }
    
    fun onMouseMove(mouseX: Double, mouseY: Double) {
        elements.values.forEach { element ->
            element.onMouseMove(mouseX, mouseY)
        }
    }
    
    private fun drawBorder(context: GuiGraphics, element: HudElement, color: Int) {
        val x = element.x.toInt()
        val y = element.y.toInt()
        val width = element.width.toInt()
        val height = element.height.toInt()
        
        // Draw rectangle outline (green border)
        context.fill(x, y, x + width, y + 1, color)  // top
        context.fill(x, y + height - 1, x + width, y + height, color)  // bottom
        context.fill(x, y, x + 1, y + height, color)  // left
        context.fill(x + width - 1, y, x + width, y + height, color)  // right
    }
    
    fun savePositions(callback: (String, Float, Float) -> Unit) {
        elements.forEach { (id, element) ->
            callback(id, element.x, element.y)
        }
    }
}
