package dev.meywy.purpie.ui.hud

import net.minecraft.client.gui.GuiGraphics

abstract class HudElement(
    var x: Float,
    var y: Float,
    val width: Float,
    val height: Float,
    val elementId: String
) {
    var isDragging = false
    private var dragOffsetX = 0f
    private var dragOffsetY = 0f
    
    abstract fun render(context: GuiGraphics, tickDelta: Float)
    
    fun onMouseDown(mouseX: Double, mouseY: Double): Boolean {
        if (isMouseOver(mouseX, mouseY)) {
            isDragging = true
            dragOffsetX = (mouseX - x).toFloat()
            dragOffsetY = (mouseY - y).toFloat()
            return true
        }
        return false
    }
    
    fun onMouseUp(): Boolean {
        val wasDragging = isDragging
        isDragging = false
        return wasDragging
    }
    
    fun onMouseMove(mouseX: Double, mouseY: Double) {
        if (isDragging) {
            x = (mouseX - dragOffsetX).toFloat()
            y = (mouseY - dragOffsetY).toFloat()
        }
    }
    
    fun isMouseOver(mouseX: Double, mouseY: Double): Boolean {
        return mouseX >= x && mouseX <= x + width &&
               mouseY >= y && mouseY <= y + height
    }
    
    fun getBounds(): Pair<Pair<Float, Float>, Pair<Float, Float>> {
        return Pair(Pair(x, y), Pair(x + width, y + height))
    }
}
