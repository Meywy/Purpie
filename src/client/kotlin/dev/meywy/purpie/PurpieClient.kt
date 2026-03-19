package dev.meywy.purpie

import dev.meywy.purpie.command.CommandManager
import dev.meywy.purpie.module.ModuleManager
import dev.meywy.purpie.ui.screen.ModuleMenuScreen
import dev.meywy.purpie.config.ConfigManager
import dev.meywy.purpie.backend.websocket.PurpieWebSocketClient
import dev.meywy.purpie.backend.BackendConstants
import dev.meywy.purpie.handlers.AuthHandler
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.Screen
import org.slf4j.LoggerFactory

object PurpieClient : ClientModInitializer {

    const val MOD_ID = "purpie"

    @JvmField
    val mc = Minecraft.getInstance()
    val logger = LoggerFactory.getLogger("Purpie")
    
    /**
     * Pending screen to be opened. Set this to a screen instance and it will be opened on the next tick.
     * This is necessary to avoid conflicts when opening screens from commands.
     */
    var screenToOpen: Screen? = null
    
    /**
     * Flag to track if auto-login has been attempted
     */
    private var autoLoginAttempted = false

    override fun onInitializeClient() {
        logger.info("Initializing Purpie Client")
        
        // Initialize config manager
        ConfigManager.load()
        ConfigManager.initAutoKickConfig()
        
        // Initialize WebSocket connection
        try {
            logger.info("Initializing WebSocket connection")
            PurpieWebSocketClient.connect(BackendConstants.WS_URL)
        } catch (e: NoClassDefFoundError) {
            logger.error("WebSocket library not found. Make sure Java-WebSocket library is properly bundled.", e)
        } catch (e: Exception) {
            logger.error("Failed to initialize WebSocket connection", e)
        }
        
        // Initialize module manager (auto-discovers modules)
        logger.info("Discovered ${ModuleManager.getAllModules().size} modules")
        
        // Register all commands (e.g., /purpie)
        CommandManager.registerAll()
        
        // Register tick event to handle screen opening and auto-login
        ClientTickEvents.START_CLIENT_TICK.register { _ ->
            // Open pending screens
            if (screenToOpen != null) {
                logger.info("Opening pending screen on tick")
                mc.setScreen(screenToOpen)
                screenToOpen = null
            }
            
            // Auto-login once per game launch
            if (!autoLoginAttempted && mc.player != null && PurpieWebSocketClient.isConnected()) {
                autoLoginAttempted = true
                val playerUUID = mc.player!!.uuid.toString()
                logger.info("Attempting auto-login with UUID: $playerUUID")
                AuthHandler.autoLogin(playerUUID)
            }
        }
        
        logger.info("Purpie initialized successfully!")
    }
    
    fun openModuleMenu() {
        logger.info("Scheduling ModuleMenuScreen to open on next tick")
        screenToOpen = ModuleMenuScreen()
    }
}
