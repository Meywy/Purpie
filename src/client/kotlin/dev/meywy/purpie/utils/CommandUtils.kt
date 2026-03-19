package dev.meywy.purpie.utils

import net.minecraft.client.Minecraft
import org.slf4j.LoggerFactory
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.*

/**
 * Utility for sending commands to the Minecraft server with rate limiting.
 * Queues commands and sends them with a 300ms delay to avoid spam kicks.
 */
object CommandUtils {
    private val logger = LoggerFactory.getLogger("CommandUtils")
    private val queue = ConcurrentLinkedQueue<String>()
    private val isProcessing = AtomicBoolean(false)
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    
    @Volatile
    private var lastSentTime = 0L
    
    /**
     * Send a command to the server (without leading slash).
     * Commands are queued and sent with rate limiting.
     * 
     * @param command The command to send (e.g., "party kick Steve")
     */
    fun sendCommand(command: String) {
        val cleanCommand = command.removePrefix("/")
        queue.add(cleanCommand)
        logger.debug("Queued command: /$cleanCommand")
        process()
    }
    
    /**
     * Send a party chat message.
     * 
     * @param message The message to send
     */
    fun sendPartyMessage(message: String) {
        sendCommand("pc $message")
    }
    
    /**
     * Send a party kick command.
     * 
     * @param username The player to kick
     */
    fun kickPlayer(username: String) {
        sendCommand("party kick $username")
    }
    
    /**
     * Clear all pending commands in the queue.
     */
    fun clearQueue() {
        val cleared = queue.size
        queue.clear()
        if (cleared > 0) {
            logger.info("Cleared $cleared pending commands from queue")
        }
    }
    
    /**
     * Get the number of commands waiting in the queue.
     */
    fun getQueueSize(): Int = queue.size
    
    /**
     * Process the command queue with rate limiting.
     */
    private fun process() {
        // If already processing, return (the current processor will handle it)
        if (!isProcessing.compareAndSet(false, true)) {
            return
        }
        
        scope.launch {
            try {
                while (queue.isNotEmpty()) {
                    val command = queue.poll() ?: break
                    
                    // Calculate wait time (300ms since last send)
                    val timeSinceLastSend = System.currentTimeMillis() - lastSentTime
                    val waitTime = 300L - timeSinceLastSend
                    
                    if (waitTime > 0) {
                        delay(waitTime)
                    }
                    
                    // Send command on main thread
                    withContext(Dispatchers.Default) {
                        Minecraft.getInstance().execute {
                            try {
                                val player = Minecraft.getInstance().player
                                if (player != null && player.connection != null) {
                                    player.connection!!.sendCommand(command)
                                    logger.debug("Sent command: /$command")
                                } else {
                                    logger.warn("Cannot send command - player or connection is null")
                                }
                            } catch (e: Exception) {
                                logger.error("Failed to send command: /$command", e)
                            }
                        }
                    }
                    
                    lastSentTime = System.currentTimeMillis()
                }
            } catch (e: Exception) {
                logger.error("Error processing command queue", e)
            } finally {
                isProcessing.set(false)
                
                // If more commands were added while processing, process again
                if (queue.isNotEmpty()) {
                    process()
                }
            }
        }
    }
    
    /**
     * Cleanup coroutine scope when shutting down.
     */
    fun shutdown() {
        scope.cancel()
        clearQueue()
    }
}
