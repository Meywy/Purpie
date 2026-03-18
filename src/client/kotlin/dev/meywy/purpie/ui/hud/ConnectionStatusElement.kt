package dev.meywy.purpie.ui.hud

import dev.meywy.purpie.backend.websocket.ConnectionStatus
import dev.meywy.purpie.backend.websocket.PurpieWebSocketClient
import dev.meywy.purpie.utils.render.Render2D
import net.minecraft.client.gui.GuiGraphics
import java.awt.Color

/**
 * HUD element that displays the WebSocket connection status.
 * Shows connection state with color-coding and clickable reconnect functionality.
 */
class ConnectionStatusElement : HudElement(
	x = 10f,
	y = 10f,
	width = 120f,
	height = 16f,
	elementId = "connection_status"
) {

	private var currentStatus = ConnectionStatus.DISCONNECTED
	private var reconnectAttempt = 0
	private var lastStatusUpdateTime = System.currentTimeMillis()
	private val STATUS_DISPLAY_TIMEOUT = 5000L // Hide after 5 seconds when connected

	init {
		// Listen for connection status changes
		PurpieWebSocketClient.onStatusChanged { status ->
			currentStatus = status
			lastStatusUpdateTime = System.currentTimeMillis()
			if (status == ConnectionStatus.RECONNECTING) {
				reconnectAttempt++
			} else if (status == ConnectionStatus.CONNECTED) {
				reconnectAttempt = 0
			}
		}
	}

	override fun render(context: GuiGraphics, tickDelta: Float) {
		val guiGraphics = context
		
		// Auto-hide when connected for too long
		if (currentStatus == ConnectionStatus.CONNECTED) {
			if (System.currentTimeMillis() - lastStatusUpdateTime > STATUS_DISPLAY_TIMEOUT) {
				return
			}
		}

		val statusText = getStatusText()
		val statusColor = getStatusColor()
		val textColor = getTextColor()

		// Draw background
		Render2D.drawRect(
			guiGraphics,
			x.toInt(),
			y.toInt(),
			width.toInt(),
			height.toInt(),
			Color(0, 0, 0, 180)
		)

		// Draw border with status color
		drawBorder(guiGraphics, statusColor)

		// Draw status indicator (colored circle)
		val circleX = (x + 4).toInt()
		val circleY = (y + height / 2).toInt()
		val circleRadius = 3
		Render2D.drawRect(
			guiGraphics,
			circleX - circleRadius,
			circleY - circleRadius,
			circleRadius * 2,
			circleRadius * 2,
			statusColor
		)

		// Draw status text
		Render2D.drawCenteredString(
			guiGraphics,
			statusText,
			(x + width / 2).toInt(),
			(y + height / 2 - 4).toInt(),
			textColor
		)
	}

	/**
	 * Get the display text for the current status
	 */
	private fun getStatusText(): String = when (currentStatus) {
		ConnectionStatus.CONNECTED -> "[●] Connected"
		ConnectionStatus.CONNECTING -> "[◐] Connecting..."
		ConnectionStatus.DISCONNECTED -> "[◯] Disconnected"
		ConnectionStatus.RECONNECTING -> "[◔] Reconnect... (${reconnectAttempt})"
	}

	/**
	 * Get the color for the status indicator
	 */
	private fun getStatusColor(): Color = when (currentStatus) {
		ConnectionStatus.CONNECTED -> Color(100, 200, 100) // Green
		ConnectionStatus.CONNECTING -> Color(100, 100, 200) // Blue
		ConnectionStatus.DISCONNECTED -> Color(200, 100, 100) // Red
		ConnectionStatus.RECONNECTING -> Color(200, 150, 100) // Yellow/Orange
	}

	/**
	 * Get the text color based on status
	 */
	private fun getTextColor(): Color = when (currentStatus) {
		ConnectionStatus.CONNECTED -> Color(200, 255, 200)
		ConnectionStatus.CONNECTING -> Color(200, 200, 255)
		ConnectionStatus.DISCONNECTED -> Color(255, 200, 200)
		ConnectionStatus.RECONNECTING -> Color(255, 220, 150)
	}

	/**
	 * Draw colored border around the element
	 */
	private fun drawBorder(guiGraphics: GuiGraphics, color: Color) {
		val borderWidth = 1

		// Top border
		Render2D.drawRect(
			guiGraphics,
			x.toInt(),
			y.toInt(),
			width.toInt(),
			borderWidth,
			color
		)

		// Bottom border
		Render2D.drawRect(
			guiGraphics,
			x.toInt(),
			(y + height - borderWidth).toInt(),
			width.toInt(),
			borderWidth,
			color
		)

		// Left border
		Render2D.drawRect(
			guiGraphics,
			x.toInt(),
			y.toInt(),
			borderWidth,
			height.toInt(),
			color
		)

		// Right border
		Render2D.drawRect(
			guiGraphics,
			(x + width - borderWidth).toInt(),
			y.toInt(),
			borderWidth,
			height.toInt(),
			color
		)
	}

}
