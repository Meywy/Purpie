package dev.meywy.purpie.utils.render

import dev.meywy.purpie.PurpieClient
import net.minecraft.client.gui.GuiGraphics
import java.awt.Color

/**
 * Utility object for 2D rendering operations.
 * Provides helper methods for drawing rectangles, text, and other UI elements.
 */
object Render2D {
    
    /**
     * Draw a filled rectangle.
     */
    fun drawRect(context: GuiGraphics, x: Int, y: Int, width: Int, height: Int, color: Color) {
        context.fill(x, y, x + width, y + height, color.rgb)
    }
    
    /**
     * Draw a filled rectangle with float coordinates.
     */
    fun drawRect(context: GuiGraphics, x: Float, y: Float, width: Float, height: Float, color: Color) {
        context.fill(x.toInt(), y.toInt(), (x + width).toInt(), (y + height).toInt(), color.rgb)
    }
    
    /**
     * Draw centered text at coordinates.
     */
    fun drawCenteredString(context: GuiGraphics, text: String, x: Int, y: Int, color: Color = Color.WHITE) {
        val font = PurpieClient.mc.font
        val stringWidth = font.width(text)
        val centerX = x - (stringWidth / 2)
        context.drawString(font, text, centerX, y, color.rgb, false)
    }
    
    /**
     * Draw string with pose matrix adjustments for proper rendering.
     */
    fun drawStringWithPose(context: GuiGraphics, text: String, x: Int, y: Int, color: Color = Color.WHITE) {
        val font = PurpieClient.mc.font
        val pose = context.pose()
        pose.pushMatrix()
        pose.translate(x.toFloat(), y.toFloat())
        context.drawString(font, text, 0, 0, color.rgb, false)
        pose.popMatrix()
    }
    
    /**
     * Get the width of text in pixels.
     */
    fun getStringWidth(text: String): Int {
        return PurpieClient.mc.font.width(text)
    }
}
