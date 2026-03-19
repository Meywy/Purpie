package dev.meywy.purpie.ui.screen

import dev.meywy.purpie.module.Module
import dev.meywy.purpie.module.ModuleManager
import dev.meywy.purpie.utils.render.Render2D
import net.minecraft.client.gui.GuiGraphics
import java.awt.Color

/**
 * Draggable panel that displays modules in a specific category.
 * Features:
 * - Drag by header to move around screen
 * - Right-click header to collapse/expand
 * - Left-click modules to toggle on/off
 * - Scrollbar if list is long
 */
class Panel(
    val category: Module.Category,
    var x: Int,
    var y: Int
) {
    private val modules = ModuleManager.getModulesByCategory(category)
    
    private val width = 120
    private val headerHeight = 22
    private val moduleButtonHeight = 16
    
    private val maxDisplayHeight = 200
    private var scrollOffset = 0f
    
    private var dragging = false
    private var dragOffsetX = 0
    private var dragOffsetY = 0
    
    var collapsed = false
    
    private val headerBg = Color(60, 20, 80, 230)
    private val bodyBg = Color(15, 15, 15, 180)
    private val enabledColor = Color(100, 200, 100, 100)
    private val hoverColor = Color(255, 255, 255, 30)
    private val borderColor = Color(180, 100, 255, 200)
    
    fun render(context: GuiGraphics, mouseX: Int, mouseY: Int) {
        // Update position if dragging
        if (dragging) {
            x = mouseX - dragOffsetX
            y = mouseY - dragOffsetY
        }
        
        // Draw header background
        Render2D.drawRect(context, x, y, width, headerHeight, headerBg)
        // Draw header border
        Render2D.drawRect(context, x, y, width, 2, borderColor)
        
        // Draw header text (category name)
        Render2D.drawCenteredString(context, category.name, x + width / 2, y + 7, Color.WHITE)
        
        // Draw body if not collapsed and has modules
        if (!collapsed && modules.isNotEmpty()) {
            val totalHeight = modules.size * moduleButtonHeight
            val visibleHeight = minOf(totalHeight, maxDisplayHeight)
            val maxScroll = maxOf(0, totalHeight - visibleHeight)
            
            // Clamp scroll
            if (scrollOffset > maxScroll) scrollOffset = maxScroll.toFloat()
            if (scrollOffset < 0) scrollOffset = 0f
            
            var drawY = y + headerHeight - scrollOffset.toInt()
            
            // Enable scissor to clip content outside panel bounds
            context.enableScissor(x, y + headerHeight, x + width, y + headerHeight + visibleHeight.toInt())
            
            modules.forEach { module ->
                if (drawY + moduleButtonHeight > y + headerHeight && drawY < y + headerHeight + visibleHeight) {
                    val isHovered = mouseX >= x && mouseX <= x + width &&
                            mouseY >= drawY && mouseY <= drawY + moduleButtonHeight &&
                            mouseY >= y + headerHeight && mouseY <= y + headerHeight + visibleHeight
                    
                    // Draw background
                    Render2D.drawRect(context, x, drawY, width, moduleButtonHeight, bodyBg)
                    
                    // Highlight if enabled
                    if (module.enabled) {
                        Render2D.drawRect(context, x, drawY, width, moduleButtonHeight, enabledColor)
                        Render2D.drawRect(context, x, drawY, 3, moduleButtonHeight, borderColor)
                    }
                    
                    // Hover effect
                    if (isHovered) {
                        Render2D.drawRect(context, x, drawY, width, moduleButtonHeight, hoverColor)
                    }
                    
                    // Draw module name text
                    Render2D.drawCenteredString(context, module.name, x + width / 2, drawY + 4, Color.WHITE)
                }
                drawY += moduleButtonHeight
            }
            
            context.disableScissor()
            
            // Draw scrollbar if needed
            if (maxScroll > 0) {
                val barHeight = (visibleHeight.toFloat() / totalHeight.toFloat()) * visibleHeight
                val barY = (y + headerHeight) + ((scrollOffset / maxScroll) * (visibleHeight - barHeight))
                
                Render2D.drawRect(context, x + width - 3, barY.toInt(), 2, barHeight.toInt(), Color.WHITE)
            }
        }
    }
    
    fun isMouseOverHeader(mx: Int, my: Int): Boolean {
        return mx >= x && mx <= x + width && my >= y && my <= y + headerHeight
    }
    
    fun isMouseInPanel(mx: Int, my: Int): Boolean {
        if (mx < x || mx > x + width) return false
        if (my < y) return false
        
        val height = if (collapsed) headerHeight else {
            val totalHeight = modules.size * moduleButtonHeight
            headerHeight + minOf(totalHeight, maxDisplayHeight)
        }
        
        return my <= y + height
    }
    
    fun mouseClicked(mx: Int, my: Int, button: Int): Boolean {
        // Header interaction
        if (isMouseOverHeader(mx, my)) {
            handleHeaderClick(mx, my, button)
            return true
        }
        
        // Module interaction (if not collapsed)
        if (collapsed || my < y + headerHeight) return false
        
        return handleModuleClick(mx, my, button)
    }
    
    /**
     * Handle mouse clicks on the panel header (drag and collapse)
     */
    private fun handleHeaderClick(mx: Int, my: Int, button: Int) {
        when (button) {
            0 -> startDragging(mx, my)
            1 -> collapsed = !collapsed
        }
    }
    
    /**
     * Start dragging the panel
     */
    private fun startDragging(mx: Int, my: Int) {
        dragging = true
        dragOffsetX = mx - x
        dragOffsetY = my - y
    }
    
    /**
     * Handle mouse clicks on module buttons
     */
    private fun handleModuleClick(mx: Int, my: Int, button: Int): Boolean {
        val totalHeight = modules.size * moduleButtonHeight
        val visibleHeight = minOf(totalHeight, maxDisplayHeight)
        
        if (my > y + headerHeight + visibleHeight) return false
        
        var moduleY = y + headerHeight - scrollOffset.toInt()
        
        modules.forEach { module ->
            if (isClickOnModule(mx, my, moduleY) && button == 0) {
                toggleModule(module)
                return true
            }
            moduleY += moduleButtonHeight
        }
        
        return false
    }
    
    /**
     * Check if click is on the given module button
     */
    private fun isClickOnModule(mx: Int, my: Int, moduleY: Int): Boolean =
        mx >= x && mx <= x + width && my >= moduleY && my <= moduleY + moduleButtonHeight
    
    /**
     * Toggle a module on/off
     */
    private fun toggleModule(module: Module) {
        module.enabled = !module.enabled
        if (module.enabled) module.onEnable() else module.onDisable()
    }
    
    fun mouseReleased(button: Int) {
        if (button == 0) {
            dragging = false
        }
    }
    
    fun mouseScrolled(mx: Int, my: Int, scrollDelta: Double): Boolean {
        if (!isMouseInPanel(mx, my) || collapsed) return false
        
        val totalHeight = modules.size * moduleButtonHeight
        val visibleHeight = minOf(totalHeight, maxDisplayHeight)
        
        if (totalHeight <= visibleHeight) return false
        
        scrollOffset -= (scrollDelta * 10).toFloat()
        return true
    }
}
